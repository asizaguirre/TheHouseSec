package com.thehousesec.management;
import org.springframework.boot.SpringApplication; import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication(scanBasePackages = "com.thehousesec") @EnableScheduling
public class CameraManagementApplication {
    public static void main(String[] args) { SpringApplication.run(CameraManagementApplication.class, args); }
}
