package com.thehousesec.recording;
import org.slf4j.*; import org.springframework.scheduling.annotation.Scheduled; import org.springframework.stereotype.Component;
import java.io.IOException; import java.nio.file.*; import java.time.Instant; import java.util.List;
/** Retention: age limit first, then total-size limit, always oldest first. */
@Component public class RetentionService {
    private static final Logger log = LoggerFactory.getLogger(RetentionService.class);
    private final RecordingProperties props; private final RecordingRepository repo;
    public RetentionService(RecordingProperties props, RecordingRepository repo) { this.props = props; this.repo = repo; }
    @Scheduled(cron = "${thehousesec.recording.retention-cron:0 30 3 * * *}")
    public void enforceRetention() {
        Instant cutoff = Instant.now().minusSeconds(props.retentionDays() * 86400L);
        repo.findByStartedAtBeforeOrderByStartedAtAsc(cutoff).forEach(r -> delete(r, "older than " + props.retentionDays() + " days"));
        long maxBytes = (long) (props.maxStorageGb() * 1024 * 1024 * 1024);
        List<Recording> all = repo.findAllByOrderByStartedAtAsc();
        long total = all.stream().mapToLong(Recording::getSizeBytes).sum();
        for (Recording r : all) {
            if (total <= maxBytes) break;
            total -= r.getSizeBytes(); delete(r, "storage above " + props.maxStorageGb() + " GB");
        }
    }
    private void delete(Recording r, String reason) {
        try { Files.deleteIfExists(Path.of(r.getFilePath())); }
        catch (IOException e) { log.warn("Could not delete {}: {}", r.getFilePath(), e.getMessage()); }
        repo.delete(r); log.info("Retention removed {} ({})", r.getFilePath(), reason);
    }
}
