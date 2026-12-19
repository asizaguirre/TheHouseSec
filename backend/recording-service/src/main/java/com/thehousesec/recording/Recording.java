package com.thehousesec.recording;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name = "recordings")
public class Recording {
    @Id private UUID id = UUID.randomUUID();
    private UUID cameraId; private String cameraName;
    @Column(length = 1024) private String filePath;
    private Instant startedAt; private Instant endedAt; private long sizeBytes; private double triggerScore;
    protected Recording() {}
    public Recording(UUID cameraId, String cameraName, String filePath, Instant startedAt, Instant endedAt, long sizeBytes, double triggerScore) {
        this.cameraId = cameraId; this.cameraName = cameraName; this.filePath = filePath;
        this.startedAt = startedAt; this.endedAt = endedAt; this.sizeBytes = sizeBytes; this.triggerScore = triggerScore;
    }
    public UUID getId(){return id;} public UUID getCameraId(){return cameraId;}
    public String getCameraName(){return cameraName;} public String getFilePath(){return filePath;}
    public Instant getStartedAt(){return startedAt;} public Instant getEndedAt(){return endedAt;}
    public long getSizeBytes(){return sizeBytes;} public double getTriggerScore(){return triggerScore;}
}
