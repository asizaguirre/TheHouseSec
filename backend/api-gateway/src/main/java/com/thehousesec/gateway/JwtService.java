package com.thehousesec.gateway;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service;
import javax.crypto.Mac; import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets; import java.security.MessageDigest;
import java.time.Instant; import java.util.*; import java.util.regex.*;
/** Validates the HS256 JWT issued by auth-service after Google login. */
@Service public class JwtService {
    private final byte[] secret;
    public JwtService(@Value("${thehousesec.jwt.secret}") String secret) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8); }
    public record Claims(String email, String role) {}
    public Optional<Claims> verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return Optional.empty();
            if (!MessageDigest.isEqual(sign(parts[0] + "." + parts[1]),
                    Base64.getUrlDecoder().decode(parts[2]))) return Optional.empty();
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            Matcher exp = Pattern.compile("\"exp\":(\\d+)").matcher(payload);
            if (!exp.find() || Long.parseLong(exp.group(1)) <= Instant.now().getEpochSecond()) return Optional.empty();
            String email = extract(payload, "sub"); String role = extract(payload, "role");
            return email == null ? Optional.empty()
                    : Optional.of(new Claims(email, role == null ? "USER" : role));
        } catch (Exception e) { return Optional.empty(); }
    }
    private static String extract(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\":\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : null; }
    private byte[] sign(String data) {
        try { Mac mac = Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(secret, "HmacSHA256"));
              return mac.doFinal(data.getBytes(StandardCharsets.UTF_8)); }
        catch (Exception e) { throw new IllegalStateException("JWT verification failed", e); } }
}
