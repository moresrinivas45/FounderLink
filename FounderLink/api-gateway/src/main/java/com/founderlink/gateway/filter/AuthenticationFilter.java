package com.founderlink.gateway.filter;

import com.founderlink.gateway.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Component
public class AuthenticationFilter extends AbstractGatewayFilterFactory<AuthenticationFilter.Config> {

    @Autowired
    private JwtUtil jwtUtil;

    public AuthenticationFilter() {
        super(Config.class);
    }

    // Define which roles can access which service paths
    private static final Map<String, List<String>> ROLE_ACCESS_MAP = Map.of(
        "/startups", List.of("ROLE_FOUNDER", "ROLE_ADMIN", "ROLE_COFOUNDER"),
        "/investments", List.of("ROLE_INVESTOR", "ROLE_ADMIN", "ROLE_FOUNDER"),
        "/teams", List.of("ROLE_FOUNDER", "ROLE_ADMIN", "ROLE_COFOUNDER"),
        "/payments", List.of("ROLE_INVESTOR", "ROLE_ADMIN", "ROLE_FOUNDER"),
        "/notifications", List.of("ROLE_FOUNDER", "ROLE_INVESTOR", "ROLE_ADMIN", "ROLE_COFOUNDER"),
        "/messages", List.of("ROLE_FOUNDER", "ROLE_INVESTOR", "ROLE_ADMIN", "ROLE_COFOUNDER"),
        "/users", List.of("ROLE_FOUNDER", "ROLE_INVESTOR", "ROLE_ADMIN", "ROLE_COFOUNDER")
    );

    @Override
    public GatewayFilter apply(Config config) {
        return ((exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            String path = request.getURI().getPath();

            // Skip auth for public endpoints
            if (path.contains("/auth")
                    || path.contains("/swagger")
                    || path.contains("/v3/api-docs")
                    || path.contains("/webjars")
                    || path.contains("-docs")) {
                return chain.filter(exchange);
            }

            // Check for Authorization header
            if (!request.getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
                return onError(exchange, "Missing authorization header", HttpStatus.UNAUTHORIZED);
            }

            String authHeader = request.getHeaders().get(HttpHeaders.AUTHORIZATION).get(0);
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                authHeader = authHeader.substring(7);
            } else {
                return onError(exchange, "Invalid authorization header format", HttpStatus.UNAUTHORIZED);
            }

            try {
                // Validate token
                jwtUtil.validateToken(authHeader);

                // Extract claims
                Claims claims = jwtUtil.extractAllClaims(authHeader);
                String email = claims.getSubject();
                String role = claims.get("role", String.class);

                // Role-based authorization check
                if (!isAuthorized(path, role)) {
                    return onError(exchange, "Access denied - insufficient role: " + role, HttpStatus.FORBIDDEN);
                }

                // Forward user info to downstream services
                ServerHttpRequest modifiedRequest = exchange.getRequest().mutate()
                        .header("X-User-Email", email)
                        .header("X-User-Role", role)
                        .build();

                return chain.filter(exchange.mutate().request(modifiedRequest).build());

            } catch (Exception e) {
                return onError(exchange, "Unauthorized - invalid token", HttpStatus.UNAUTHORIZED);
            }
        });
    }

    private boolean isAuthorized(String path, String role) {
        for (Map.Entry<String, List<String>> entry : ROLE_ACCESS_MAP.entrySet()) {
            if (path.startsWith(entry.getKey())) {
                return entry.getValue().contains(role);
            }
        }
        // If path not in map, allow any authenticated user
        return true;
    }

    private Mono<Void> onError(ServerWebExchange exchange, String err, HttpStatus httpStatus) {
        exchange.getResponse().setStatusCode(httpStatus);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json");
        String body = "{\"error\":\"" + err + "\"}";
        return exchange.getResponse().writeWith(
            Mono.just(exchange.getResponse().bufferFactory().wrap(body.getBytes()))
        );
    }

    public static class Config {
    }
}
