package com.thehousesec.notification;
import org.springframework.boot.context.properties.ConfigurationProperties;
/** All channels are optional and off until their credentials are provided. */
@ConfigurationProperties("thehousesec.notification")
public record NotificationProperties(int cooldownSeconds, String telegramBotToken, String telegramChatId,
        String discordWebhookUrl, String emailTo, String emailFrom) {
    public NotificationProperties { if (cooldownSeconds < 0) cooldownSeconds = 60; }
    public boolean telegramEnabled() { return notBlank(telegramBotToken) && notBlank(telegramChatId); }
    public boolean discordEnabled() { return notBlank(discordWebhookUrl); }
    public boolean emailEnabled() { return notBlank(emailTo); }
    private static boolean notBlank(String s) { return s != null && !s.isBlank(); }
}
