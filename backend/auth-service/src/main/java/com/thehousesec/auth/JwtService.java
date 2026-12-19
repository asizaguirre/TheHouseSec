package com.thehousesec.auth;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service;
import javax.crypto.Mac; import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets; import java.security.MessageDigest;
import java.time.Instant; import java.util.*; import java.util.regex.*;
/** HS256 JWT issued after Google login; the API gateway validates it on every route. */
@Service public class JwtService {
    private final byte[] secret; private final long ttlSeconds;
    public JwtService(@Value("${thehousesec.jwt.secret}") String secret,
                      @Value("${thehousesec.jwt.ttl-seconds:43200}") long ttlSeconds) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8); this.ttlSeconds = ttlSeconds; }
    public record Claims(String email, String role, long exp) {}
    public String issue(AppUser user) {
        long exp = Instant.now().getEpochSecond() + ttlSeconds;
        String header = b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = b64("{\"sub\":\"" + user.getEmail() + "\",\"role\":\"" + user.getRole()
                + "\",\"name\":\"" + escape(user.getName()) + "\",\"exp\":" + exp + "}");
        String data = header + "." + payload;
        return data + "." + b64(sign(data));
    }
    public Optional<Claims> verify(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) return Optional.empty();
            if (!MessageDigest.isEqual(sign(parts[0] + "." + parts[1]),
                    Base64.getUrlDecoder().decode(parts[2]))) return Optional.empty();
            String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            String email = extract(payload, "sub"); String role = extract(payload, "role");
            Matcher m = Pattern.compile("\"exp\":(\\d+)").matcher(payload);
            if (email == null || !m.find()) return Optional.empty();
            long exp = Long.parseLong(m.group(1));
            if (exp <= Instant.now().getEpochSecond()) return Optional.empty();
            return Optional.of(new Claims(email, role == null ? "USER" : role, exp));
        } catch (Exception e) { return Optional.empty(); }
    }
    private static String extract(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\":\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : null; }
    private static String escape(String s) { return s == null ? "" : s.replace("\\","").replace("\"","'"); }
    private byte[] sign(String data) {
        try { Mac mac = Mac.getInstance("HmacSHA256"); mac.init(new SecretKeySpec(secret, "HmacSHA256"));
              return mac.doFinal(data.getBytes(StandardCharsets.UTF_8)); }
        catch (Exception e) { throw new IllegalStateException("JWT signing failed", e); } }
    private static String b64(String s) { return b64(s.getBytes(StandardCharsets.UTF_8)); }
    private static String b64(byte[] b) { return Base64.getUrlEncoder().withoutPadding().encodeToString(b); }
}
