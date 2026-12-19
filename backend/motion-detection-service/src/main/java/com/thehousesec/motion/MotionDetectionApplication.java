package com.thehousesec.motion;
import org.springframework.boot.SpringApplication; import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication(scanBasePackages = "com.thehousesec") @EnableScheduling
@EnableConfigurationProperties(MotionProperties.class)
public class MotionDetectionApplication {
    public static void main(String[] args) { SpringApplication.run(MotionDetectionApplication.class, args); }
}
