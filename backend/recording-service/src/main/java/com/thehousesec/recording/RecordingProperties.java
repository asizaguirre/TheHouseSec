package com.thehousesec.recording;
import org.springframework.boot.context.properties.ConfigurationProperties;
/**
 * preBufferSeconds: how much video before the motion is kept (ring buffer).
 * postBufferSeconds: recording continues this long after the LAST motion.
 * Retention: delete after retentionDays and/or above maxStorageGb (oldest first).
 */
@ConfigurationProperties("thehousesec.recording")
public record RecordingProperties(String managementUrl, String basePath, String ffmpegPath,
        int preBufferSeconds, int postBufferSeconds, int maxRecordingSeconds,
        int segmentSeconds, int segmentWrap, int retentionDays, double maxStorageGb) {
    public RecordingProperties {
        if (managementUrl == null || managementUrl.isBlank()) managementUrl = "http://localhost:8082";
        if (basePath == null || basePath.isBlank()) basePath = "/recordings";
        if (ffmpegPath == null || ffmpegPath.isBlank()) ffmpegPath = "ffmpeg";
        if (preBufferSeconds <= 0) preBufferSeconds = 5;
        if (postBufferSeconds <= 0) postBufferSeconds = 30;
        if (maxRecordingSeconds <= 0) maxRecordingSeconds = 600;
        if (segmentSeconds <= 0) segmentSeconds = 2;
        if (segmentWrap <= 0) segmentWrap = 900;   // 900 x 2s = 30min ring per camera
        if (retentionDays <= 0) retentionDays = 30;
        if (maxStorageGb <= 0) maxStorageGb = 100;
    }
}
