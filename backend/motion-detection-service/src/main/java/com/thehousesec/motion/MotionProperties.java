package com.thehousesec.motion;
import org.springframework.boot.context.properties.ConfigurationProperties;
/**
 * Global defaults; per-camera sensitivity/minArea/cooldown from
 * camera-management-service override these when set.
 * sensitivity = minimum fraction of changed pixels (0..1) to call it motion.
 */
@ConfigurationProperties("thehousesec.motion")
public record MotionProperties(String managementUrl, double sensitivity, int minArea,
        int cooldownSeconds, int pixelThreshold, int frameSkip, int refreshSeconds) {
    public MotionProperties {
        if (managementUrl == null || managementUrl.isBlank()) managementUrl = "http://localhost:8082";
        if (sensitivity <= 0) sensitivity = 0.02;
        if (minArea <= 0) minArea = 800;
        if (cooldownSeconds < 0) cooldownSeconds = 15;
        if (pixelThreshold <= 0) pixelThreshold = 25;
        if (frameSkip < 0) frameSkip = 2;          // analyse 1 of every (frameSkip+1) frames
        if (refreshSeconds <= 0) refreshSeconds = 30;
    }
}
