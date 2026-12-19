package com.thehousesec.management;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service;
import javax.crypto.Cipher; import javax.crypto.spec.*;
import java.nio.charset.StandardCharsets; import java.security.*; import java.util.Base64;
/** AES-GCM encryption for camera passwords at rest. Key comes from CAMERA_SECRET_KEY. */
@Service public class CryptoService {
    private final SecretKeySpec key;
    public CryptoService(@Value("${thehousesec.camera-secret-key:change-me-camera-secret}") String secret) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
        this.key = new SecretKeySpec(hash, "AES");
    }
    public String encrypt(String plain) {
        if (plain == null || plain.isEmpty()) return null;
        try { byte[] iv = new byte[12]; SecureRandom.getInstanceStrong().nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding"); c.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
            byte[] out = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] all = new byte[iv.length + out.length]; System.arraycopy(iv,0,all,0,iv.length);
            System.arraycopy(out,0,all,iv.length,out.length);
            return Base64.getEncoder().encodeToString(all);
        } catch (Exception e) { throw new IllegalStateException("encrypt failed", e); }
    }
    public String decrypt(String encoded) {
        if (encoded == null) return null;
        try { byte[] all = Base64.getDecoder().decode(encoded);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, all, 0, 12));
            return new String(c.doFinal(all, 12, all.length - 12), StandardCharsets.UTF_8);
        } catch (Exception e) { throw new IllegalStateException("decrypt failed (wrong CAMERA_SECRET_KEY?)", e); }
    }
}
