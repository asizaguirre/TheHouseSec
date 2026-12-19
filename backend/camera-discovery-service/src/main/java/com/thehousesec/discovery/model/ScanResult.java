package com.thehousesec.discovery.model;
import java.time.Instant; import java.util.List;
public record ScanResult(String subnet, int hostsScanned, long durationMs,
        List<DiscoveredCamera> cameras, Instant scannedAt) {}
