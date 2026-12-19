package com.thehousesec.management;
import com.thehousesec.common.dto.CameraConfigDto; import com.thehousesec.common.util.RtspUrls;
import org.slf4j.*; import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.net.*; import java.time.Instant; import java.util.*;
@Service public class CameraService {
    private static final Logger log = LoggerFactory.getLogger(CameraService.class);
    private final CameraRepository repo; private final CryptoService crypto;
    public CameraService(CameraRepository repo, CryptoService crypto) { this.repo = repo; this.crypto = crypto; }

    @Transactional public Camera create(CameraDtos.CameraRequest r) {
        Camera c = new Camera(); apply(c, r, true); Camera saved = repo.save(c);
        log.info("Camera registered: {} ({})", saved.getName(), RtspUrls.mask(saved.getRtspUrl())); return saved;
    }
    @Transactional public Camera update(UUID id, CameraDtos.CameraRequest r) {
        Camera c = get(id); apply(c, r, false); return repo.save(c);
    }
    private void apply(Camera c, CameraDtos.CameraRequest r, boolean isNew) {
        c.setName(r.name()); c.setRtspUrl(r.rtspUrl());
        c.setIp(r.ip() != null && !r.ip().isBlank() ? r.ip() : RtspUrls.host(r.rtspUrl()));
        if (r.username() != null) c.setUsername(r.username());
        if (r.password() != null && !r.password().isBlank()) c.setPasswordEncrypted(crypto.encrypt(r.password()));
        if (r.sensitivity() != null) c.setSensitivity(r.sensitivity());
        if (r.minArea() != null) c.setMinArea(r.minArea());
        if (r.cooldownSeconds() != null) c.setCooldownSeconds(r.cooldownSeconds());
        if (r.enabled() != null) c.setEnabled(r.enabled());
    }
    public Camera get(UUID id) { return repo.findById(id).orElseThrow(() -> new NoSuchElementException("camera not found: " + id)); }
    public List<Camera> list() { return repo.findAll(); }
    @Transactional public void delete(UUID id) { repo.delete(get(id)); log.info("Camera removed: {}", id); }

    /** Full config for motion/recording services. Only reachable inside the local network. */
    public List<CameraConfigDto> internalConfigs() {
        return repo.findByEnabledTrue().stream().map(c -> new CameraConfigDto(c.getId(), c.getName(),
            c.getRtspUrl(), c.getUsername(), crypto.decrypt(c.getPasswordEncrypted()),
            c.getSensitivity(), c.getMinArea(), c.getCooldownSeconds(), c.isEnabled(), c.getStatus().name())).toList();
    }
    /** TCP health check against the RTSP port, every 30s. */
    @Scheduled(fixedDelayString = "${thehousesec.health-check-ms:30000}")
    @Transactional public void healthCheckAll() {
        for (Camera c : repo.findAll()) {
            boolean up = tcpReachable(RtspUrls.host(c.getRtspUrl()), RtspUrls.port(c.getRtspUrl(), 554), 1500);
            Camera.Status next = up ? Camera.Status.ONLINE : Camera.Status.OFFLINE;
            if (next != c.getStatus()) log.info("Camera {} is now {}", c.getName(), next);
            c.setStatus(next); if (up) c.setLastSeenAt(Instant.now()); repo.save(c);
        }
    }
    static boolean tcpReachable(String host, int port, int timeoutMs) {
        if (host == null) return false;
        try (Socket s = new Socket()) { s.connect(new InetSocketAddress(host, port), timeoutMs); return true; }
        catch (Exception e) { return false; }
    }
}
