package com.thehousesec.management;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name = "cameras")
public class Camera {
    public enum Status { ONLINE, OFFLINE, UNKNOWN }
    @Id private UUID id = UUID.randomUUID();
    private String name; private String ip;
    @Column(length = 1024) private String rtspUrl;
    private String username;
    @Column(length = 1024) private String passwordEncrypted;
    private double sensitivity = 0.02; private int minArea = 800; private int cooldownSeconds = 15;
    private boolean enabled = true;
    @Enumerated(EnumType.STRING) private Status status = Status.UNKNOWN;
    private Instant lastSeenAt; private Instant createdAt = Instant.now(); private Instant updatedAt = Instant.now();
    public UUID getId(){return id;} public String getName(){return name;} public void setName(String v){name=v;}
    public String getIp(){return ip;} public void setIp(String v){ip=v;}
    public String getRtspUrl(){return rtspUrl;} public void setRtspUrl(String v){rtspUrl=v;}
    public String getUsername(){return username;} public void setUsername(String v){username=v;}
    public String getPasswordEncrypted(){return passwordEncrypted;} public void setPasswordEncrypted(String v){passwordEncrypted=v;}
    public double getSensitivity(){return sensitivity;} public void setSensitivity(double v){sensitivity=v;}
    public int getMinArea(){return minArea;} public void setMinArea(int v){minArea=v;}
    public int getCooldownSeconds(){return cooldownSeconds;} public void setCooldownSeconds(int v){cooldownSeconds=v;}
    public boolean isEnabled(){return enabled;} public void setEnabled(boolean v){enabled=v;}
    public Status getStatus(){return status;} public void setStatus(Status v){status=v;}
    public Instant getLastSeenAt(){return lastSeenAt;} public void setLastSeenAt(Instant v){lastSeenAt=v;}
    public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
    @PreUpdate void touch(){ updatedAt = Instant.now(); }
}
