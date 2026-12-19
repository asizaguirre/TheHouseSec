package com.thehousesec.discovery;
import org.springframework.boot.SpringApplication; import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.thehousesec.discovery.config.DiscoveryProperties;
@SpringBootApplication(scanBasePackages = "com.thehousesec")
@EnableConfigurationProperties(DiscoveryProperties.class)
public class CameraDiscoveryApplication {
    public static void main(String[] args) { SpringApplication.run(CameraDiscoveryApplication.class, args); }
}
