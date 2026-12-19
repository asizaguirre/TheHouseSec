package com.thehousesec.motion;
import com.thehousesec.common.dto.CameraConfigDto; import com.thehousesec.common.event.*;
import com.thehousesec.common.util.RtspUrls;
import org.bytedeco.javacv.*; import org.bytedeco.opencv.global.opencv_core;
import org.bytedeco.opencv.global.opencv_imgproc; import org.bytedeco.opencv.opencv_core.*;
import org.slf4j.*; import org.springframework.amqp.rabbit.core.RabbitTemplate;
import java.time.Instant; import java.util.UUID; import java.util.concurrent.atomic.*;
/**
 * One worker per camera: RTSP ingest via FFmpeg (JavaCV), motion by frame
 * differencing in OpenCV (gray -> blur -> absdiff -> threshold -> count).
 * Publishes MotionDetectedEvent with score + changed pixels, honoring the
 * per-camera cooldown. Reconnects with exponential backoff on stream drops.
 */
public class MotionWorker implements Runnable {
    private static final Logger log = LoggerFactory.getLogger(MotionWorker.class);
    private final CameraConfigDto camera; private final MotionProperties props; private final RabbitTemplate rabbit;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private volatile Instant lastMotionAt; private volatile double lastScore; private volatile boolean connected;

    public MotionWorker(CameraConfigDto camera, MotionProperties props, RabbitTemplate rabbit) {
        this.camera = camera; this.props = props; this.rabbit = rabbit;
    }
    public void stop() { running.set(false); }
    public boolean isConnected() { return connected; }
    public Instant lastMotionAt() { return lastMotionAt; }
    public double lastScore() { return lastScore; }
    public CameraConfigDto camera() { return camera; }

    @Override public void run() {
        long backoffMs = 2_000;
        while (running.get()) {
            try { streamLoop(); backoffMs = 2_000; }
            catch (Exception e) {
                connected = false;
                if (!running.get()) break;
                log.warn("[{}] stream error ({}), reconnecting in {}ms", camera.name(), e.getMessage(), backoffMs);
                sleep(backoffMs); backoffMs = Math.min(backoffMs * 2, 60_000);
            }
        }
        log.info("[{}] motion worker stopped", camera.name());
    }
    private void streamLoop() throws Exception {
        double sensitivity = camera.sensitivity() > 0 ? camera.sensitivity() : props.sensitivity();
        int minArea = camera.minArea() > 0 ? camera.minArea() : props.minArea();
        int cooldown = camera.cooldownSeconds() >= 0 ? camera.cooldownSeconds() : props.cooldownSeconds();
        log.info("[{}] connecting to {} (sensitivity={}, minArea={}, cooldown={}s)",
                camera.name(), RtspUrls.mask(camera.rtspUrl()), sensitivity, minArea, cooldown);
        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(camera.rtspUrl())) {
            grabber.setOption("rtsp_transport", "tcp");
            grabber.setOption("stimeout", "5000000");       // 5s socket timeout (microseconds)
            grabber.setOption("fflags", "nobuffer");
            grabber.start();
            connected = true;
            log.info("[{}] stream open: {}x{}", camera.name(), grabber.getImageWidth(), grabber.getImageHeight());
            OpenCVFrameConverter.ToMat converter = new OpenCVFrameConverter.ToMat();
            Mat previousGray = null; long frameIndex = 0; Instant lastEventAt = Instant.EPOCH;
            Frame frame;
            while (running.get() && (frame = grabber.grabImage()) != null) {
                if (++frameIndex % (props.frameSkip() + 1) != 0) continue;
                Mat current = converter.convert(frame);
                if (current == null || current.empty()) continue;
                Mat gray = new Mat();
                opencv_imgproc.cvtColor(current, gray, opencv_imgproc.COLOR_BGR2GRAY);
                opencv_imgproc.GaussianBlur(gray, gray, new Size(21, 21), 0);
                if (previousGray != null && previousGray.rows() == gray.rows() && previousGray.cols() == gray.cols()) {
                    Mat diff = new Mat(); opencv_core.absdiff(previousGray, gray, diff);
                    Mat mask = new Mat();
                    opencv_imgproc.threshold(diff, mask, props.pixelThreshold(), 255, opencv_imgproc.THRESH_BINARY);
                    int changed = opencv_core.countNonZero(mask);
                    double score = (double) changed / (gray.rows() * gray.cols());
                    lastScore = score;
                    boolean motion = changed >= minArea && score >= sensitivity;
                    if (motion && Instant.now().isAfter(lastEventAt.plusSeconds(cooldown))) {
                        lastEventAt = Instant.now(); lastMotionAt = lastEventAt;
                        log.info("[{}] MOTION score={} changedPixels={}", camera.name(),
                                String.format("%.4f", score), changed);
                        rabbit.convertAndSend(EventTopics.EXCHANGE, EventTopics.MOTION_DETECTED,
                            new MotionDetectedEvent(UUID.randomUUID(), camera.id(), camera.name(),
                                camera.rtspUrl(), lastEventAt, score, changed));
                    }
                    diff.release(); mask.release();
                }
                if (previousGray != null) previousGray.release();
                previousGray = gray;
            }
            if (previousGray != null) previousGray.release();
            if (running.get()) throw new IllegalStateException("stream ended (grab returned null)");
        } finally { connected = false; }
    }
    private static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
}
