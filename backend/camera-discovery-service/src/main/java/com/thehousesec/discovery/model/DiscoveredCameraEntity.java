package com.thehousesec.discovery.model;
import jakarta.persistence.*; import java.time.Instant; import java.util.*;
/** A camera found by discovery, persisted in PostgreSQL (Neon in production). */
@Entity @Table(name = "discovered_cameras", uniqueConstraints =
        @UniqueConstraint(columnNames = {"ip", "rtspPort", "rtspPath"}))
public class DiscoveredCameraEntity {
    @Id private UUID id = UUID.randomUUID();
    private String ip; private int rtspPort; private String rtspPath;
    @Column(length = 1024) private String rtspUrlMasked;
    private String openPorts; private String vendorHint; private boolean streamValidated;
    private Instant firstSeenAt = Instant.now(); private Instant lastSeenAt = Instant.now();
    protected DiscoveredCameraEntity() {}
    public DiscoveredCameraEntity(DiscoveredCamera c) { updateFrom(c); }
    public void updateFrom(DiscoveredCamera c) {
        this.ip = c.ip(); this.rtspPort = c.rtspPort(); this.rtspPath = c.rtspPath();
        this.rtspUrlMasked = c.rtspUrlMasked(); this.vendorHint = c.vendorHint();
        this.streamValidated = c.streamValidated(); this.lastSeenAt = c.discoveredAt();
        this.openPorts = c.openPorts().toString().replaceAll("[\\[\\] ]", "");
    }
    public DiscoveredCamera toDto() {
        List<Integer> ports = openPorts == null || openPorts.isBlank() ? List.of()
            : Arrays.stream(openPorts.split(",")).map(Integer::parseInt).toList();
        return new DiscoveredCamera(ip, rtspPort, rtspPath, rtspUrlMasked, ports,
                vendorHint, streamValidated, lastSeenAt);
    }
    public String getIp(){return ip;} public int getRtspPort(){return rtspPort;} public String getRtspPath(){return rtspPath;}
}
