package com.thehousesec.recording;
import com.thehousesec.common.event.*;
import org.slf4j.*; import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate; import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.io.*; import java.nio.file.*; import java.time.*; import java.time.format.DateTimeFormatter;
import java.util.*; import java.util.concurrent.*;
/**
 * Event-driven recording. On MotionDetectedEvent a session opens covering
 * [motion - preBuffer, lastMotion + postBuffer]; further motion extends it.
 * When the deadline passes, the ring-buffer segments for that window are
 * concatenated into /recordings/{cameraId}/{yyyy-MM-dd}/{HH-mm-ss}.mp4.
 * Only motion windows ever become permanent files.
 */
@Component public class RecordingSessionManager {
    private static final Logger log = LoggerFactory.getLogger(RecordingSessionManager.class);
    private final RecordingProperties props; private final PreBufferManager buffers;
    private final RecordingRepository repo; private final RabbitTemplate rabbit;
    private final ConcurrentMap<UUID, Session> sessions = new ConcurrentHashMap<>();
    private final ExecutorService finalizeExecutor = Executors.newVirtualThreadPerTaskExecutor();

    static final class Session {
        final UUID cameraId; final String cameraName; final Instant startedAt; final double triggerScore;
        volatile Instant deadline; volatile Instant lastMotionAt;
        Session(UUID id, String name, Instant startedAt, Instant deadline, double score) {
            this.cameraId = id; this.cameraName = name; this.startedAt = startedAt;
            this.deadline = deadline; this.lastMotionAt = Instant.now(); this.triggerScore = score; }
    }
    public RecordingSessionManager(RecordingProperties props, PreBufferManager buffers,
            RecordingRepository repo, RabbitTemplate rabbit) {
        this.props = props; this.buffers = buffers; this.repo = repo; this.rabbit = rabbit;
    }
    @RabbitListener(queues = RecordingQueues.MOTION_QUEUE)
    public void onMotion(MotionDetectedEvent event) {
        buffers.ensureBuffer(event.cameraId(), event.cameraName(), event.rtspUrl());
        Instant now = Instant.now();
        sessions.compute(event.cameraId(), (id, existing) -> {
            if (existing == null) {
                Instant start = event.timestamp().minusSeconds(props.preBufferSeconds());
                log.info("[{}] recording started (pre-buffer {}s, post-buffer {}s)",
                        event.cameraName(), props.preBufferSeconds(), props.postBufferSeconds());
                return new Session(id, event.cameraName(), start,
                        now.plusSeconds(props.postBufferSeconds()), event.score());
            }
            existing.lastMotionAt = now;
            existing.deadline = now.plusSeconds(props.postBufferSeconds());
            log.debug("[{}] motion again — recording extended to {}", event.cameraName(), existing.deadline);
            return existing;
        });
    }
    /** Closes sessions whose post-buffer expired (or that hit the max duration). */
    @Scheduled(fixedDelay = 2000)
    public void closeExpiredSessions() {
        Instant now = Instant.now();
        sessions.forEach((id, session) -> {
            boolean expired = now.isAfter(session.deadline);
            boolean tooLong = Duration.between(session.startedAt, now).getSeconds() >= props.maxRecordingSeconds();
            if ((expired || tooLong) && sessions.remove(id, session)) {
                finalizeExecutor.submit(() -> finalizeSession(session, now));
            }
        });
    }
    public Set<UUID> recordingCameraIds() { return sessions.keySet(); }

    private void finalizeSession(Session session, Instant endedAt) {
        try {
            List<Path> segments = buffers.segmentsBetween(session.cameraId, session.startedAt, endedAt);
            if (segments.isEmpty()) {
                log.warn("[{}] no segments in window {}..{} — nothing saved (stream down?)",
                        session.cameraName, session.startedAt, endedAt); return;
            }
            // Copy segments first: the ring keeps overwriting while we concat.
            Path tmpDir = Files.createTempDirectory("thehousesec-" + session.cameraId + "-");
            List<Path> copies = new ArrayList<>();
            int i = 0;
            for (Path seg : segments) {
                Path copy = tmpDir.resolve(String.format("part%04d.ts", i++));
                Files.copy(seg, copy, StandardCopyOption.REPLACE_EXISTING); copies.add(copy);
            }
            ZoneId zone = ZoneId.systemDefault();
            LocalDateTime startLocal = LocalDateTime.ofInstant(session.startedAt, zone);
            Path outDir = Path.of(props.basePath(), session.cameraId.toString(),
                    startLocal.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")));
            Files.createDirectories(outDir);
            Path out = outDir.resolve(startLocal.format(DateTimeFormatter.ofPattern("HH-mm-ss")) + ".mp4");
            if (!concat(copies, out, tmpDir)) { log.error("[{}] ffmpeg concat failed", session.cameraName); return; }
            long size = Files.size(out);
            Recording saved = repo.save(new Recording(session.cameraId, session.cameraName,
                    out.toString(), session.startedAt, endedAt, size, session.triggerScore));
            log.info("[{}] recording saved: {} ({} KB, {} segments)", session.cameraName, out, size / 1024, copies.size());
            rabbit.convertAndSend(EventTopics.EXCHANGE, EventTopics.RECORDING_COMPLETED,
                new RecordingCompletedEvent(UUID.randomUUID(), saved.getId(), session.cameraId,
                    out.toString(), session.startedAt, endedAt, size));
            deleteRecursively(tmpDir);
        } catch (Exception e) { log.error("[{}] finalize failed: {}", session.cameraName, e.getMessage(), e); }
    }
    private boolean concat(List<Path> parts, Path out, Path tmpDir) throws Exception {
        Path list = tmpDir.resolve("concat.txt");
        List<String> lines = parts.stream().map(p -> "file '" + p.toAbsolutePath() + "'").toList();
        Files.write(list, lines);
        // Fast path: stream copy. Fallback: re-encode (mixed keyframes from some YooSee firmwares).
        if (runFfmpeg(List.of(props.ffmpegPath(), "-hide_banner", "-loglevel", "error", "-y",
                "-f", "concat", "-safe", "0", "-i", list.toString(), "-c", "copy",
                "-movflags", "+faststart", out.toString()))) return true;
        log.warn("Stream-copy concat failed, retrying with re-encode");
        return runFfmpeg(List.of(props.ffmpegPath(), "-hide_banner", "-loglevel", "error", "-y",
                "-f", "concat", "-safe", "0", "-i", list.toString(),
                "-c:v", "libx264", "-preset", "veryfast", "-an",
                "-movflags", "+faststart", out.toString()));
    }
    private boolean runFfmpeg(List<String> cmd) throws Exception {
        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        String output = new String(p.getInputStream().readAllBytes());
        boolean done = p.waitFor(120, TimeUnit.SECONDS);
        if (!done) { p.destroyForcibly(); log.error("ffmpeg timed out"); return false; }
        if (p.exitValue() != 0) log.error("ffmpeg exit={}: {}", p.exitValue(), output.strip());
        return p.exitValue() == 0;
    }
    private static void deleteRecursively(Path dir) {
        try (var walk = Files.walk(dir)) { walk.sorted(Comparator.reverseOrder()).forEach(p -> {
            try { Files.deleteIfExists(p); } catch (IOException ignored) {} }); }
        catch (IOException ignored) {}
    }
}
