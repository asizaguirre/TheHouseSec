package com.thehousesec.gateway;
import org.springframework.cloud.gateway.filter.*; import org.springframework.core.Ordered;
import org.springframework.http.*; import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange; import reactor.core.publisher.Mono;
/**
 * Protects every API route. Public: health + the Google OAuth flow itself.
 * Authenticated USERs can read (GET); writes and discovery require ADMIN.
 */
@Component public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {
    private final JwtService jwt;
    public JwtAuthGlobalFilter(JwtService jwt) { this.jwt = jwt; }
    @Override public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        HttpMethod method = exchange.getRequest().getMethod();
        if (path.startsWith("/oauth2/") || path.startsWith("/login/")
                || path.startsWith("/actuator/health") || method == HttpMethod.OPTIONS)
            return chain.filter(exchange);
        String auth = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        String token = (auth != null && auth.startsWith("Bearer ")) ? auth.substring(7)
                : exchange.getRequest().getQueryParams().getFirst("token"); // <video> fallback
        var claims = token == null ? java.util.Optional.<JwtService.Claims>empty() : jwt.verify(token);
        if (claims.isEmpty()) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
        boolean readOnly = method == HttpMethod.GET || method == HttpMethod.HEAD;
        if (!readOnly && !"ADMIN".equals(claims.get().role())) {
            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
            return exchange.getResponse().setComplete();
        }
        ServerWebExchange mutated = exchange.mutate().request(r -> r
                .header("X-User-Email", claims.get().email())
                .header("X-User-Role", claims.get().role())).build();
        return chain.filter(mutated);
    }
    @Override public int getOrder() { return -100; }
}
