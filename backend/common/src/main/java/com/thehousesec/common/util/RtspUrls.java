package com.thehousesec.common.util;
import java.net.URI; import java.net.URLEncoder; import java.nio.charset.StandardCharsets;
/** RTSP URL building/masking helpers. Passwords are never logged. */
public final class RtspUrls {
    private RtspUrls() {}
    public static String build(String ip, int port, String path, String username, String password) {
        String p = path.startsWith("/") ? path : "/" + path;
        if (username == null || username.isBlank()) return "rtsp://" + ip + ":" + port + p;
        String auth = enc(username) + (password == null || password.isEmpty() ? "" : ":" + enc(password));
        return "rtsp://" + auth + "@" + ip + ":" + port + p;
    }
    public static String mask(String url) {
        if (url == null) return null;
        // Mask auth password and XM/YooSee-style path password
        // (/user=admin_password=secret_channel=1_stream=0.sdp).
        return url.replaceFirst("(rtsp://[^:/@]+):[^@]*@", "$1:****@")
                  .replaceAll("(?i)(_password=)[^_&/]*", "$1****")
                  .replaceAll("(?i)([?&]password=)[^&]*", "$1****");
    }
    public static String host(String url) { try { return URI.create(url).getHost(); } catch (Exception e) { return null; } }
    public static int port(String url, int fallback) {
        try { int p = URI.create(url).getPort(); return p > 0 ? p : fallback; } catch (Exception e) { return fallback; }
    }
    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20"); }
}
