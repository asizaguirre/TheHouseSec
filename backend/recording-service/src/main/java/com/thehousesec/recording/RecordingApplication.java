package com.thehousesec.recording;
import org.springframework.boot.SpringApplication; import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication(scanBasePackages = "com.thehousesec") @EnableScheduling
@EnableConfigurationProperties(RecordingProperties.class)
public class RecordingApplication {
    public static void main(String[] args) { SpringApplication.run(RecordingApplication.class, args); }
}
