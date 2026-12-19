package com.thehousesec.notification;
import org.springframework.web.bind.annotation.*; import java.util.Map;
@RestController @RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationProperties props;
    public NotificationController(NotificationProperties props) { this.props = props; }
    @GetMapping("/status") public Map<String,Object> status() {
        return Map.of("telegram", props.telegramEnabled(), "discord", props.discordEnabled(),
            "email", props.emailEnabled(), "cooldownSeconds", props.cooldownSeconds());
    }
}
