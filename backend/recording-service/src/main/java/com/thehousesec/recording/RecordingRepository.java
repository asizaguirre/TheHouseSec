package com.thehousesec.recording;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant; import java.util.*;
public interface RecordingRepository extends JpaRepository<Recording, UUID> {
    List<Recording> findAllByOrderByStartedAtDesc();
    List<Recording> findByCameraIdOrderByStartedAtDesc(UUID cameraId);
    List<Recording> findByStartedAtBeforeOrderByStartedAtAsc(Instant cutoff);
    List<Recording> findAllByOrderByStartedAtAsc();
}
