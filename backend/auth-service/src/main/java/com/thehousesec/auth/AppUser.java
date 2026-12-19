package com.thehousesec.auth;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name = "app_users")
public class AppUser {
    public enum Role { ADMIN, USER }
    @Id private UUID id = UUID.randomUUID();
    @Column(unique = true, nullable = false) private String email;
    private String name; @Column(length = 1024) private String pictureUrl;
    @Enumerated(EnumType.STRING) private Role role = Role.USER;
    private Instant createdAt = Instant.now(); private Instant lastLoginAt = Instant.now();
    protected AppUser() {}
    public AppUser(String email, String name, String pictureUrl, Role role) {
        this.email = email; this.name = name; this.pictureUrl = pictureUrl; this.role = role; }
    public UUID getId(){return id;} public String getEmail(){return email;}
    public String getName(){return name;} public void setName(String v){name=v;}
    public String getPictureUrl(){return pictureUrl;} public void setPictureUrl(String v){pictureUrl=v;}
    public Role getRole(){return role;} public void setRole(Role v){role=v;}
    public Instant getCreatedAt(){return createdAt;}
    public Instant getLastLoginAt(){return lastLoginAt;} public void setLastLoginAt(Instant v){lastLoginAt=v;}
}
