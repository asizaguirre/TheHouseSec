package com.thehousesec.discovery.model;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface DiscoveredCameraRepository extends JpaRepository<DiscoveredCameraEntity, UUID> {
    Optional<DiscoveredCameraEntity> findByIpAndRtspPortAndRtspPath(String ip, int rtspPort, String rtspPath);
}
