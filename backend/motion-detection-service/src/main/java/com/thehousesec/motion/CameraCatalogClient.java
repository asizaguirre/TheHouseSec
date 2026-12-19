package com.thehousesec.motion;
import com.thehousesec.common.dto.CameraConfigDto;
import org.slf4j.*; import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component; import org.springframework.web.client.RestClient;
import java.time.Duration; import java.util.List;
/** Polls camera-management-service for the enabled camera list. */
@Component public class CameraCatalogClient {
    private static final Logger log = LoggerFactory.getLogger(CameraCatalogClient.class);
    private final RestClient http;
    public CameraCatalogClient(MotionProperties props) {
        this.http = RestClient.builder().baseUrl(props.managementUrl())
            .requestFactory(new org.springframework.http.client.SimpleClientHttpRequestFactory() {{
                setConnectTimeout(Duration.ofSeconds(3)); setReadTimeout(Duration.ofSeconds(5)); }}).build();
    }
    public List<CameraConfigDto> enabledCameras() {
        try {
            List<CameraConfigDto> cameras = http.get().uri("/internal/cameras").retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return cameras == null ? List.of() : cameras;
        } catch (Exception e) {
            log.warn("Could not fetch cameras from management service: {}", e.getMessage());
            return List.of();
        }
    }
}
