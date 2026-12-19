package com.thehousesec.auth;
import jakarta.servlet.http.*;
import org.slf4j.*; import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*; import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.*; import org.springframework.security.web.authentication.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import java.io.IOException; import java.net.URLEncoder; import java.nio.charset.StandardCharsets;
/**
 * Login exclusively with Google (OAuth2 / OpenID Connect).
 * Flow: frontend -> GET /oauth2/authorization/google -> Google consent ->
 * GET /login/oauth2/code/google -> user is provisioned (admin e-mail becomes
 * ADMIN, others USER) -> JWT issued -> redirect to the frontend with the
 * token in the URL fragment (#token=...), which never reaches any server log.
 * Every /api/** route requires authentication; only health + OAuth are public.
 */
@Configuration public class SecurityConfig {
    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);
    private final JwtAuthenticationFilter jwtFilter;
    private final UserProvisioningService provisioning;
    private final JwtService jwt;
    private final String frontendUrl;
    public SecurityConfig(JwtAuthenticationFilter jwtFilter, UserProvisioningService provisioning,
            JwtService jwt, @Value("${thehousesec.frontend-url:http://localhost:3000}") String frontendUrl) {
        this.jwtFilter = jwtFilter; this.provisioning = provisioning; this.jwt = jwt; this.frontendUrl = frontendUrl; }

    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)) // session only for the OAuth handshake; API itself is JWT-stateless
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/oauth2/**", "/login/**", "/error").permitAll()
                .anyRequest().authenticated())
            .oauth2Login(oauth -> oauth.successHandler(this::onGoogleSuccess)
                                       .failureHandler((req, res, ex) -> {
                                           log.warn("Google login failed: {}", ex.getMessage());
                                           res.sendRedirect(frontendUrl + "/#login_error=1"); }))
            .exceptionHandling(ex -> ex.authenticationEntryPoint(
                    (req, res, e) -> res.sendError(HttpStatus.UNAUTHORIZED.value())))
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
    private void onGoogleSuccess(HttpServletRequest req, HttpServletResponse res, Authentication authentication)
            throws IOException {
        OidcUser google = (OidcUser) authentication.getPrincipal();
        String email = google.getEmail();
        if (email == null || !Boolean.TRUE.equals(google.getEmailVerified())) {
            log.warn("Google login rejected: e-mail missing or unverified");
            res.sendRedirect(frontendUrl + "/#login_error=email_not_verified"); return;
        }
        AppUser user = provisioning.provision(email, google.getFullName(), google.getPicture());
        String token = jwt.issue(user);
        log.info("Google login OK: {} role={}", user.getEmail(), user.getRole());
        res.sendRedirect(frontendUrl + "/#token=" + URLEncoder.encode(token, StandardCharsets.UTF_8));
    }
}
