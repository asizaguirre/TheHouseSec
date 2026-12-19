package com.thehousesec.common.event;
import java.time.Instant; import java.util.UUID;
/**
 * Published by motion-detection-service. {@code score} is the fraction of
 * changed pixels (0..1). {@code rtspUrl} lets recording-service act even if
 * the camera was just registered; it stays inside the local network/broker.
 */
public record MotionDetectedEvent(UUID eventId, UUID cameraId, String cameraName,
        String rtspUrl, Instant timestamp, double score, int changedPixels) {}
