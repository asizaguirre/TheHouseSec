package com.thehousesec.auth;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequestMapping("/api/auth")
public class AuthController {
    private final AppUserRepository repo;
    public AuthController(AppUserRepository repo) { this.repo = repo; }
    /** Current user, from the JWT. The frontend calls this right after login. */
    @GetMapping("/me") public Map<String,Object> me(Authentication authentication) {
        AppUser user = repo.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        return Map.of("email", user.getEmail(), "name", user.getName() == null ? "" : user.getName(),
            "pictureUrl", user.getPictureUrl() == null ? "" : user.getPictureUrl(),
            "role", user.getRole().name());
    }
}
