package com.thehousesec.discovery.service;
import com.thehousesec.common.event.*; import com.thehousesec.common.util.RtspUrls;
import com.thehousesec.discovery.config.DiscoveryProperties;
import com.thehousesec.discovery.model.*;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.*; import org.springframework.amqp.rabbit.core.RabbitTemplate; import org.springframework.stereotype.Service;
import java.time.Instant; import java.util.*; import java.util.concurrent.*; import java.util.concurrent.atomic.AtomicBoolean;
/**
 * Scans the LAN for RTSP cameras with first-class YooSee support:
 * ports 554/5000/80/8080/8554, paths /onvif1 /onvif2 /11 /live.sdp /stream1 /h264,
 * configurable credentials, ffprobe validation, CameraDiscoveredEvent per find.
 * Runs on virtual threads (Java 21) bounded by a semaphore; every network
 * operation has an explicit timeout so one dead host never stalls the scan.
 */
@Service public class CameraDiscoveryService {
    private static final Logger log = LoggerFactory.getLogger(CameraDiscoveryService.class);
    private final DiscoveryProperties props; private final SubnetDetector subnets;
    private final PortScanner ports; private final RtspProbe rtsp;
    private final FfprobeStreamValidator ffprobe; private final HttpFingerprintService fingerprint;
    private final RabbitTemplate rabbit; private final DiscoveredCameraRepository repository;
    private final ConcurrentMap<String, DiscoveredCamera> found = new ConcurrentHashMap<>();
    private final AtomicBoolean scanning = new AtomicBoolean(false);

    public CameraDiscoveryService(DiscoveryProperties props, SubnetDetector subnets, PortScanner ports,
            RtspProbe rtsp, FfprobeStreamValidator ffprobe, HttpFingerprintService fingerprint,
            RabbitTemplate rabbit, DiscoveredCameraRepository repository) {
        this.props = props; this.subnets = subnets; this.ports = ports; this.rtsp = rtsp;
        this.ffprobe = ffprobe; this.fingerprint = fingerprint; this.rabbit = rabbit;
        this.repository = repository;
    }
    /** Found cameras: live scan results merged with everything persisted in the DB (Neon). */
    public List<DiscoveredCamera> foundCameras() {
        Map<String, DiscoveredCamera> merged = new TreeMap<>();
        try { repository.findAll().forEach(e -> merged.put(
                e.getIp() + ":" + e.getRtspPort() + e.getRtspPath(), e.toDto())); }
        catch (Exception e) { log.warn("Could not read discovered cameras from DB: {}", e.getMessage()); }
        found.forEach(merged::put);
        return merged.values().stream().sorted(Comparator.comparing(DiscoveredCamera::ip)).toList();
    }
    public ScanResult discover(ScanRequest req) {
        if (!scanning.compareAndSet(false, true)) throw new IllegalStateException("A discovery scan is already running");
        long start = System.currentTimeMillis();
        try {
            String subnet = req != null && req.subnet() != null ? req.subnet() : props.subnet();
            String user = req != null && req.username() != null ? req.username() : props.username();
            String pass = req != null && req.password() != null ? req.password() : props.password();
            SubnetDetector.Subnet net = subnets.resolve(subnet);
            log.info("Discovery started: subnet={} hosts={} ports={} user={}", net.cidr(), net.hosts().size(), props.ports(), user);
            Semaphore gate = new Semaphore(props.concurrency());
            try (ExecutorService exec = Executors.newVirtualThreadPerTaskExecutor()) {
                List<Future<?>> futures = new ArrayList<>();
                for (String ip : net.hosts()) futures.add(exec.submit(() -> {
                    gate.acquireUninterruptibly();
                    try { inspectHost(ip, user, pass); } finally { gate.release(); }
                    return null;
                }));
                for (Future<?> f : futures) {
                    try { f.get(120, TimeUnit.SECONDS); }
                    catch (TimeoutException e) { f.cancel(true); log.warn("Host inspection timed out and was cancelled"); }
                    catch (Exception e) { log.debug("Host inspection failed: {}", e.getMessage()); }
                }
            }
            long duration = System.currentTimeMillis() - start;
            log.info("Discovery finished: {} camera(s) found in {}ms", found.size(), duration);
            return new ScanResult(net.cidr(), net.hosts().size(), duration, foundCameras(), Instant.now());
        } finally { scanning.set(false); }
    }
    private void inspectHost(String ip, String user, String pass) {
        List<Integer> open = ports.scan(ip, props.ports(), props.connectTimeoutMs());
        if (open.isEmpty()) return;
        log.info("Host {} open ports {}", ip, open);
        Integer rtspPort = open.contains(554) ? 554 : (open.contains(8554) ? 8554 : null);
        if (rtspPort == null) return; // HTTP-only device: not a streamable camera for us
        DiscoveredCamera best = null;
        for (String path : props.rtspPaths()) {
            RtspProbe.ProbeResult probe = rtsp.probe(ip, rtspPort, path, user, pass, props.rtspTimeoutMs());
            if (probe.status() == 404 || probe.status() == -1) continue;
            String url = RtspUrls.build(ip, rtspPort, path, user, pass);
            boolean validated = probe.hasVideoSdp()
                    || (props.validateWithFfprobe() && ffprobe.validate(props.ffprobePath(), url, props.ffprobeTimeoutSeconds()));
            log.info("Candidate {}:{} {} -> RTSP {} validated={}", ip, rtspPort, path, probe.status(), validated);
            DiscoveredCamera candidate = new DiscoveredCamera(ip, rtspPort, path, RtspUrls.mask(url),
                    open, fingerprint.fingerprint(ip, open), validated, Instant.now());
            if (best == null || (validated && !best.streamValidated())) best = candidate;
            if (validated) break; // first working path wins (usually /onvif1 on YooSee)
        }
        if (best != null) register(best);
    }
    @Transactional
    private void register(DiscoveredCamera camera) {
        persist(camera);
        String key = camera.ip() + ":" + camera.rtspPort() + camera.rtspPath();
        DiscoveredCamera previous = found.put(key, camera);
        if (previous == null || previous.streamValidated() != camera.streamValidated()) {
            log.info("Camera discovered: {} {} vendor={} validated={}",
                    camera.ip(), camera.rtspPath(), camera.vendorHint(), camera.streamValidated());
            rabbit.convertAndSend(EventTopics.EXCHANGE, EventTopics.CAMERA_DISCOVERED,
                new CameraDiscoveredEvent(UUID.randomUUID(), camera.ip(), camera.rtspPort(), camera.rtspPath(),
                    camera.rtspUrlMasked(), camera.openPorts(), camera.vendorHint(),
                    camera.streamValidated(), camera.discoveredAt()));
        }
    }
    /** Upserts the found camera into PostgreSQL (Neon). DB failure never breaks a scan. */
    private void persist(DiscoveredCamera camera) {
        try {
            DiscoveredCameraEntity entity = repository
                .findByIpAndRtspPortAndRtspPath(camera.ip(), camera.rtspPort(), camera.rtspPath())
                .orElseGet(() -> new DiscoveredCameraEntity(camera));
            entity.updateFrom(camera);
            repository.save(entity);
            log.info("Discovered camera saved to DB: {} {}", camera.ip(), camera.rtspPath());
        } catch (Exception e) {
            log.warn("Could not save discovered camera {} to DB: {}", camera.ip(), e.getMessage());
        }
    }
}
