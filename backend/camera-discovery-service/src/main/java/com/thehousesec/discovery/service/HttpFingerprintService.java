package com.thehousesec.discovery.service;
import org.slf4j.*; import org.springframework.stereotype.Component;
import java.net.*; import java.net.http.*; import java.time.Duration; import java.util.List;
/** Best-effort vendor fingerprint over HTTP/ONVIF ports (5000 is the classic YooSee ONVIF port). */
@Component public class HttpFingerprintService {
    private static final Logger log = LoggerFactory.getLogger(HttpFingerprintService.class);
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(800)).build();
    public String fingerprint(String ip, List<Integer> openPorts) {
        boolean yooseeHint = openPorts.contains(5000);
        for (int port : List.of(5000, 80, 8080)) {
            if (!openPorts.contains(port)) continue;
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create("http://" + ip + ":" + port + "/"))
                        .timeout(Duration.ofMillis(1200)).GET().build();
                HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
                String haystack = (res.headers().firstValue("server").orElse("") + " " + res.body()).toLowerCase();
                if (haystack.contains("yoosee")) return "YooSee";
                if (haystack.contains("onvif")) yooseeHint = true;
            } catch (Exception e) { log.debug("HTTP fingerprint {}:{} failed: {}", ip, port, e.getMessage()); }
        }
        return yooseeHint ? "YooSee/ONVIF (provável)" : "IP camera (genérica)";
    }
}
