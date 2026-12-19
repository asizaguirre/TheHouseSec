package com.thehousesec.common.event;
import java.time.Instant; import java.util.List; import java.util.UUID;
/** Published when discovery finds (or re-validates) a camera. Never carries the password. */
public record CameraDiscoveredEvent(UUID eventId, String ip, int rtspPort, String rtspPath,
        String rtspUrlMasked, List<Integer> openPorts, String vendorHint,
        boolean streamValidated, Instant discoveredAt) {}
