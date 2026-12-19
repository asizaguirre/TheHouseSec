package com.thehousesec.auth;
import org.slf4j.*; import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
/**
 * Automatic user registration on first Google login.
 * The configured admin e-mail (ADMIN_EMAIL, default arquitetossti@gmail.com)
 * is promoted to ADMIN on every login; everyone else starts as USER.
 * A manually promoted ADMIN is never demoted by a later login.
 */
@Service public class UserProvisioningService {
    private static final Logger log = LoggerFactory.getLogger(UserProvisioningService.class);
    private final AppUserRepository repo; private final String adminEmail;
    public UserProvisioningService(AppUserRepository repo,
            @Value("${thehousesec.admin-email:arquitetossti@gmail.com}") String adminEmail) {
        this.repo = repo; this.adminEmail = adminEmail.trim().toLowerCase(); }
    @Transactional public AppUser provision(String email, String name, String pictureUrl) {
        String normalized = email.trim().toLowerCase();
        boolean isAdminEmail = normalized.equals(adminEmail);
        AppUser user = repo.findByEmailIgnoreCase(normalized).orElseGet(() -> {
            AppUser created = new AppUser(normalized, name, pictureUrl,
                    isAdminEmail ? AppUser.Role.ADMIN : AppUser.Role.USER);
            log.info("New user registered via Google: {} role={}", normalized, created.getRole());
            return created;
        });
        if (isAdminEmail && user.getRole() != AppUser.Role.ADMIN) {
            user.setRole(AppUser.Role.ADMIN);
            log.info("Admin e-mail {} promoted to ADMIN", normalized);
        }
        user.setName(name); user.setPictureUrl(pictureUrl); user.setLastLoginAt(Instant.now());
        return repo.save(user);
    }
}
