package com.thehousesec.common.event;
import java.time.Instant; import java.util.UUID;
public record RecordingCompletedEvent(UUID eventId, UUID recordingId, UUID cameraId,
        String filePath, Instant startedAt, Instant endedAt, long sizeBytes) {}
