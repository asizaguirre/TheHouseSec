package com.thehousesec.discovery.config;
import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.List;
/**
 * Discovery tuning. Credentials default to the YooSee convention
 * (user {@code admin} + the RTSP/NVR password set in the YooSee app).
 */
@ConfigurationProperties("thehousesec.discovery")
public record DiscoveryProperties(
        String subnet,                 // CIDR, e.g. 192.168.1.0/24; empty = auto-detect
        String username, String password,
        List<Integer> ports, List<String> rtspPaths,
        int connectTimeoutMs, int rtspTimeoutMs, int concurrency,
        boolean validateWithFfprobe, String ffprobePath, int ffprobeTimeoutSeconds) {
    public DiscoveryProperties {
        if (username == null || username.isBlank()) username = "admin";
        if (password == null) password = "";
        if (ports == null || ports.isEmpty()) ports = List.of(554, 5000, 80, 8080, 8554);
        if (rtspPaths == null || rtspPaths.isEmpty())
            rtspPaths = List.of("/onvif1", "/onvif2", "/11", "/live.sdp", "/stream1", "/h264");
        if (connectTimeoutMs <= 0) connectTimeoutMs = 400;
        if (rtspTimeoutMs <= 0) rtspTimeoutMs = 2500;
        if (concurrency <= 0) concurrency = 128;
        if (ffprobePath == null || ffprobePath.isBlank()) ffprobePath = "ffprobe";
        if (ffprobeTimeoutSeconds <= 0) ffprobeTimeoutSeconds = 8;
    }
}
