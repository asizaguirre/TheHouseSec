package com.thehousesec.common.dto;
import java.util.UUID;
/** Internal view of a camera (service-to-service only, never exposed by the gateway). */
public record CameraConfigDto(UUID id, String name, String rtspUrl, String username, String password,
        double sensitivity, int minArea, int cooldownSeconds, boolean enabled, String status) {}
