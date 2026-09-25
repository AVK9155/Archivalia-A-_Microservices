package com.archivalia.gateway.filter;

import com.archivalia.gateway.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * AUTH FILTER - Runs on every request to protected routes.
 *
 * WHAT THIS FILTER DOES (step by step):
 * 1. Client sends: GET /api/books with header "Authorization: Bearer eyJhbGci..."
 * 2. Gateway intercepts the request BEFORE forwarding it
 * 3. Filter checks: Does request have Authorization header?
 *    - NO header -> return 401 Unauthorized immediately
 * 4. Filter extracts the token (removes "Bearer " prefix)
 * 5. Validates the token using JwtUtil
 *    - Invalid/expired -> return 401 Unauthorized
 * 6. Token valid -> forward request to Book Service
 *
 * This means microservices DON'T need to implement auth themselves!
 * The gateway is the single security checkpoint.
 */
@Component
public class AuthFilter extends AbstractGatewayFilterFactory<AuthFilter.Config> {

    @Autowired
    private JwtUtil jwtUtil;

    public AuthFilter() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            // Step 1: Check if Authorization header exists
            if (!exchange.getRequest().getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
                return onError(exchange, "Missing Authorization header. Please login first.");
            }

            // Step 2: Extract the token value
            String authHeader = exchange.getRequest().getHeaders().get(HttpHeaders.AUTHORIZATION).get(0);

            // Token format: "Bearer eyJhbGci..."
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return onError(exchange, "Invalid Authorization header format. Use: Bearer <token>");
            }

            // Remove "Bearer " prefix (7 characters) to get just the token
            String token = authHeader.substring(7);

            // Step 3: Validate the token
            if (!jwtUtil.isTokenValid(token)) {
                return onError(exchange, "Invalid or expired JWT token. Please login again.");
            }

            // Step 4: Token is valid! Add user info to headers for downstream services
            String username = jwtUtil.extractUsername(token);
            String role = jwtUtil.extractRole(token);

            // Forward request with additional headers so microservices know who's calling
            ServerWebExchange modifiedExchange = exchange.mutate()
                    .request(exchange.getRequest().mutate()
                            .header("X-Auth-User", username)
                            .header("X-Auth-Role", role)
                            .build())
                    .build();

            // Step 5: Forward the request to the actual microservice
            return chain.filter(modifiedExchange);
        };
    }

    /**
     * Helper: Return HTTP 401 Unauthorized response with error message.
     */
    private Mono<Void> onError(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json");
        var buffer = exchange.getResponse().bufferFactory()
                .wrap(("{\"error\": \"" + message + "\"}").getBytes());
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    // Required config class (empty - no config needed for this filter)
    public static class Config {}
}
