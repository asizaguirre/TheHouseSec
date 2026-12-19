package com.thehousesec.management;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface CameraRepository extends JpaRepository<Camera, UUID> {
    List<Camera> findByEnabledTrue();
}
