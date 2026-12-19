package com.thehousesec.discovery.service;
import com.thehousesec.common.util.RtspUrls;
import org.slf4j.*; import org.springframework.stereotype.Component;
import java.io.*; import java.nio.charset.StandardCharsets; import java.util.concurrent.TimeUnit;
/**
 * Definitive validation: ffprobe must actually open the stream and report a
 * video track. Handles Digest auth, which the raw DESCRIBE probe cannot.
 * Note: the URL (with password) is a process argument — acceptable on a
 * single-user local box; disable with DISCOVERY_VALIDATE_FFPROBE=false if not.
 */
@Component public class FfprobeStreamValidator {
    private static final Logger log = LoggerFactory.getLogger(FfprobeStreamValidator.class);
    public boolean validate(String ffprobePath, String rtspUrl, int timeoutSeconds) {
        Process process = null;
        try {
            process = new ProcessBuilder(ffprobePath, "-v", "error", "-rtsp_transport", "tcp",
                    "-timeout", String.valueOf(timeoutSeconds * 1_000_000),
                    "-show_entries", "stream=codec_type", "-of", "csv=p=0", rtspUrl)
                    .redirectErrorStream(true).start();
            Process p = process;
            String output = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!p.waitFor(timeoutSeconds + 2L, TimeUnit.SECONDS)) {
                p.destroyForcibly(); log.debug("ffprobe timed out for {}", RtspUrls.mask(rtspUrl)); return false;
            }
            boolean ok = p.exitValue() == 0 && output.contains("video");
            log.debug("ffprobe {} -> exit={} video={}", RtspUrls.mask(rtspUrl), p.exitValue(), ok);
            return ok;
        } catch (IOException e) {
            log.warn("ffprobe not available ({}): {}. Falling back to RTSP DESCRIBE result.", ffprobePath, e.getMessage());
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); if (process != null) process.destroyForcibly(); return false;
        }
    }
}
