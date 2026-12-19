package com.thehousesec.recording;
import com.thehousesec.common.dto.CameraConfigDto; import com.thehousesec.common.util.RtspUrls;
import org.slf4j.*; import org.springframework.core.ParameterizedTypeReference;
import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import jakarta.annotation.PreDestroy;
import java.io.*; import java.nio.file.*; import java.time.*; import java.util.*; import java.util.concurrent.*;
/**
 * Keeps a rolling ring buffer per camera: ffmpeg writes 2s MPEG-TS segments
 * with -segment_wrap, endlessly overwriting the oldest. Nothing is retained
 * permanently here — segments only become a recording when motion fires.
 * This is what makes a true pre-buffer possible with a single RTSP pull.
 * Resilient: a dead ffmpeg is restarted with backoff by the supervisor loop.
 */
@Component public class PreBufferManager {
    private static final Logger log = LoggerFactory.getLogger(PreBufferManager.class);
    private final RecordingProperties props; private final RestClient http;
    private final ConcurrentMap<UUID, BufferProcess> buffers = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, CameraConfigDto> knownCameras = new ConcurrentHashMap<>();

    public PreBufferManager(RecordingProperties props) {
        this.props = props;
        this.http = RestClient.builder().baseUrl(props.managementUrl()).build();
    }
    public record BufferProcess(CameraConfigDto camera, Process process, Path dir, Instant startedAt) {}

    @Scheduled(fixedDelay = 30000, initialDelay = 3000)
    public void reconcile() {
        List<CameraConfigDto> cameras;
        try {
            cameras = http.get().uri("/internal/cameras").retrieve().body(new ParameterizedTypeReference<>() {});
            if (cameras == null) cameras = List.of();
        } catch (Exception e) { log.warn("Could not fetch cameras: {}", e.getMessage()); return; }
        Set<UUID> wanted = new HashSet<>();
        for (CameraConfigDto cam : cameras) {
            wanted.add(cam.id()); knownCameras.put(cam.id(), cam);
            BufferProcess current = buffers.get(cam.id());
            boolean dead = current != null && !current.process().isAlive();
            boolean changed = current != null && !current.camera().rtspUrl().equals(cam.rtspUrl());
            if (current == null || dead || changed) {
                if (current != null) stop(current);
                start(cam);
            }
        }
        buffers.keySet().removeIf(id -> { if (wanted.contains(id)) return false;
            stop(buffers.get(id)); knownCameras.remove(id); return true; });
    }
    /** Ensures a buffer exists for an event camera even before the next reconcile. */
    public void ensureBuffer(UUID cameraId, String cameraName, String rtspUrl) {
        if (!buffers.containsKey(cameraId) && rtspUrl != null) {
            log.info("Starting on-demand pre-buffer for {} (no pre-roll for this first event)", cameraName);
            start(new CameraConfigDto(cameraId, cameraName, rtspUrl, null, null, 0, 0, 0, true, "UNKNOWN"));
        }
    }
    public Optional<BufferProcess> buffer(UUID cameraId) { return Optional.ofNullable(buffers.get(cameraId)); }
    public Collection<BufferProcess> buffers() { return buffers.values(); }

    private void start(CameraConfigDto cam) {
        try {
            Path dir = Path.of(props.basePath(), ".prebuffer", cam.id().toString());
            Files.createDirectories(dir);
            List<String> cmd = List.of(props.ffmpegPath(), "-hide_banner", "-loglevel", "error",
                "-rtsp_transport", "tcp", "-timeout", "5000000", "-i", cam.rtspUrl(),
                "-c", "copy", "-an", "-f", "segment",
                "-segment_time", String.valueOf(props.segmentSeconds()),
                "-segment_wrap", String.valueOf(props.segmentWrap()),
                "-reset_timestamps", "1", dir.resolve("seg%04d.ts").toString());
            Process process = new ProcessBuilder(cmd).redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.appendTo(dir.resolve("ffmpeg.log").toFile())).start();
            buffers.put(cam.id(), new BufferProcess(cam, process, dir, Instant.now()));
            log.info("[{}] pre-buffer started ({})", cam.name(), RtspUrls.mask(cam.rtspUrl()));
        } catch (IOException e) { log.error("[{}] failed to start pre-buffer ffmpeg: {}", cam.name(), e.getMessage()); }
    }
    private void stop(BufferProcess bp) {
        if (bp == null) return;
        bp.process().destroy();
        try { if (!bp.process().waitFor(5, TimeUnit.SECONDS)) bp.process().destroyForcibly(); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); bp.process().destroyForcibly(); }
        log.info("[{}] pre-buffer stopped", bp.camera().name());
    }
    /** Segments whose file time falls inside [from, to], oldest first. */
    public List<Path> segmentsBetween(UUID cameraId, Instant from, Instant to) {
        BufferProcess bp = buffers.get(cameraId);
        if (bp == null) return List.of();
        try (var stream = Files.list(bp.dir())) {
            return stream.filter(p -> p.getFileName().toString().endsWith(".ts"))
                .filter(p -> { try { Instant t = Files.getLastModifiedTime(p).toInstant();
                        return !t.isBefore(from) && !t.isAfter(to.plusSeconds(props.segmentSeconds())); }
                    catch (IOException e) { return false; } })
                .sorted(Comparator.comparing(p -> { try { return Files.getLastModifiedTime(p).toInstant(); }
                    catch (IOException e) { return Instant.EPOCH; } }))
                .toList();
        } catch (IOException e) { log.warn("Listing pre-buffer segments failed: {}", e.getMessage()); return List.of(); }
    }
    @PreDestroy void shutdown() { buffers.values().forEach(this::stop); }
}
