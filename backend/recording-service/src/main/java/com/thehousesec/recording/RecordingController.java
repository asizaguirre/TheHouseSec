package com.thehousesec.recording;
import org.springframework.core.io.*; import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.nio.file.*; import java.time.Instant; import java.util.*;
@RestController @RequestMapping("/api/recordings")
public class RecordingController {
    private final RecordingRepository repo; private final RecordingSessionManager sessions;
    private final RecordingProperties props;
    public RecordingController(RecordingRepository repo, RecordingSessionManager sessions, RecordingProperties props) {
        this.repo = repo; this.sessions = sessions; this.props = props; }
    public record RecordingDto(UUID id, UUID cameraId, String cameraName, Instant startedAt,
            Instant endedAt, long sizeBytes, double triggerScore) {
        static RecordingDto of(Recording r) { return new RecordingDto(r.getId(), r.getCameraId(), r.getCameraName(),
            r.getStartedAt(), r.getEndedAt(), r.getSizeBytes(), r.getTriggerScore()); }
    }
    @GetMapping public List<RecordingDto> list(@RequestParam(required = false) UUID cameraId) {
        List<Recording> all = cameraId == null ? repo.findAllByOrderByStartedAtDesc()
                : repo.findByCameraIdOrderByStartedAtDesc(cameraId);
        return all.stream().map(RecordingDto::of).toList();
    }
    @GetMapping("/{id}/download") public ResponseEntity<Resource> download(@PathVariable UUID id) throws Exception {
        Recording r = repo.findById(id).orElseThrow(() -> new NoSuchElementException("recording not found"));
        Path file = Path.of(r.getFilePath());
        if (!Files.exists(file)) throw new NoSuchElementException("recording file missing on disk");
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("video/mp4"))
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getFileName() + "\"")
            .body(new FileSystemResource(file));
    }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable UUID id) throws Exception {
        Recording r = repo.findById(id).orElseThrow(() -> new NoSuchElementException("recording not found"));
        Files.deleteIfExists(Path.of(r.getFilePath())); repo.delete(r);
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/status") public Map<String,Object> status() {
        long totalBytes = repo.findAll().stream().mapToLong(Recording::getSizeBytes).sum();
        return Map.of("recordingCameraIds", sessions.recordingCameraIds(),
            "totalRecordings", repo.count(), "totalBytes", totalBytes,
            "retentionDays", props.retentionDays(), "maxStorageGb", props.maxStorageGb(),
            "preBufferSeconds", props.preBufferSeconds(), "postBufferSeconds", props.postBufferSeconds());
    }
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String,String>> notFound(NoSuchElementException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage())); }
}
