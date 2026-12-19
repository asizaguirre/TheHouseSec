package com.thehousesec.motion;
import org.springframework.web.bind.annotation.*;
import java.time.Instant; import java.util.*;
@RestController @RequestMapping("/api/motion")
public class MotionController {
    private final MotionSupervisor supervisor; private final MotionProperties props;
    public MotionController(MotionSupervisor supervisor, MotionProperties props) {
        this.supervisor = supervisor; this.props = props; }
    public record CameraMotionStatus(UUID cameraId, String cameraName, boolean connected,
            Instant lastMotionAt, double lastScore, boolean motionRecent) {}
    @GetMapping("/status") public List<CameraMotionStatus> status() {
        Instant recent = Instant.now().minusSeconds(30);
        return supervisor.workers().stream().map(w -> new CameraMotionStatus(w.camera().id(), w.camera().name(),
            w.isConnected(), w.lastMotionAt(), w.lastScore(),
            w.lastMotionAt() != null && w.lastMotionAt().isAfter(recent))).toList();
    }
    @GetMapping("/config") public Map<String,Object> config() {
        return Map.of("sensitivity", props.sensitivity(), "minArea", props.minArea(),
            "cooldownSeconds", props.cooldownSeconds(), "pixelThreshold", props.pixelThreshold());
    }
}
