package com.thehousesec.discovery.model;
import java.time.Instant; import java.util.List;
public record DiscoveredCamera(String ip, int rtspPort, String rtspPath, String rtspUrlMasked,
        List<Integer> openPorts, String vendorHint, boolean streamValidated, Instant discoveredAt) {}
