package com.thehousesec.management;
import com.thehousesec.common.util.RtspUrls; import jakarta.validation.constraints.*;
import java.time.Instant; import java.util.UUID;
public final class CameraDtos {
    private CameraDtos() {}
    public record CameraRequest(
        @NotBlank String name, String ip, @NotBlank String rtspUrl, String username, String password,
        @DecimalMin("0.0") @DecimalMax("1.0") Double sensitivity, @Min(0) Integer minArea,
        @Min(0) Integer cooldownSeconds, Boolean enabled) {}
    /** Public view — password is never returned, RTSP URL is masked. */
    public record CameraResponse(UUID id, String name, String ip, String rtspUrlMasked, String username,
        double sensitivity, int minArea, int cooldownSeconds, boolean enabled, String status,
        Instant lastSeenAt, Instant createdAt) {
        static CameraResponse of(Camera c) {
            return new CameraResponse(c.getId(), c.getName(), c.getIp(), RtspUrls.mask(c.getRtspUrl()),
                c.getUsername(), c.getSensitivity(), c.getMinArea(), c.getCooldownSeconds(),
                c.isEnabled(), c.getStatus().name(), c.getLastSeenAt(), c.getCreatedAt());
        }
    }
}
