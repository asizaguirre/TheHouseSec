package com.thehousesec.notification;
import com.thehousesec.common.event.*;
import org.slf4j.*; import org.springframework.amqp.core.*; import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.*; import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender; import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.time.*; import java.time.format.DateTimeFormatter; import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
/** Sends motion alerts to Telegram / Discord / Email, with per-camera cooldown. */
@Component public class NotificationListener {
    private static final Logger log = LoggerFactory.getLogger(NotificationListener.class);
    public static final String QUEUE = "notification.motion-detected";
    private final NotificationProperties props; private final RestClient http = RestClient.create();
    private final JavaMailSender mailSender; private final Map<UUID, Instant> lastSent = new ConcurrentHashMap<>();
    public NotificationListener(NotificationProperties props, Optional<JavaMailSender> mailSender) {
        this.props = props; this.mailSender = mailSender.orElse(null); }
    @Bean org.springframework.amqp.core.Queue notificationQueue() { return QueueBuilder.durable(QUEUE).build(); }
    @Bean Binding notificationBinding(org.springframework.amqp.core.Queue notificationQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(notificationQueue).to(eventsExchange).with(EventTopics.MOTION_DETECTED); }

    @RabbitListener(queues = QUEUE)
    public void onMotion(MotionDetectedEvent event) {
        Instant now = Instant.now();
        Instant last = lastSent.get(event.cameraId());
        if (last != null && now.isBefore(last.plusSeconds(props.cooldownSeconds()))) return;
        lastSent.put(event.cameraId(), now);
        String when = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault()).format(event.timestamp());
        String text = "🚨 The House Sec — movimento detectado\nCâmera: " + event.cameraName()
                + "\nQuando: " + when + "\nScore: " + String.format("%.1f%%", event.score() * 100);
        log.info("Notifying motion on {} (telegram={}, discord={}, email={})",
                event.cameraName(), props.telegramEnabled(), props.discordEnabled(), props.emailEnabled());
        if (props.telegramEnabled()) sendTelegram(text);
        if (props.discordEnabled()) sendDiscord(text);
        if (props.emailEnabled()) sendEmail(event, text);
    }
    private void sendTelegram(String text) {
        try { http.post().uri("https://api.telegram.org/bot" + props.telegramBotToken() + "/sendMessage")
                .body(Map.of("chat_id", props.telegramChatId(), "text", text)).retrieve().toBodilessEntity(); }
        catch (Exception e) { log.warn("Telegram notification failed: {}", e.getMessage()); }
    }
    private void sendDiscord(String text) {
        try { http.post().uri(props.discordWebhookUrl()).body(Map.of("content", text)).retrieve().toBodilessEntity(); }
        catch (Exception e) { log.warn("Discord notification failed: {}", e.getMessage()); }
    }
    private void sendEmail(MotionDetectedEvent event, String text) {
        if (mailSender == null) { log.warn("Email configured but no SMTP sender available"); return; }
        try { SimpleMailMessage msg = new SimpleMailMessage();
            msg.setTo(props.emailTo());
            if (props.emailFrom() != null && !props.emailFrom().isBlank()) msg.setFrom(props.emailFrom());
            msg.setSubject("[The House Sec] Movimento: " + event.cameraName()); msg.setText(text);
            mailSender.send(msg);
        } catch (Exception e) { log.warn("Email notification failed: {}", e.getMessage()); }
    }
}
