package com.archivalia.gateway.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

/**
 * JWT UTILITY - Validates JWT tokens at the Gateway level.
 *
 * WHAT IS JWT (JSON Web Token)?
 * A JWT looks like: xxxxx.yyyyy.zzzzz (three parts separated by dots)
 *   - Header (xxxxx): Algorithm used (e.g., HS256)
 *   - Payload (yyyyy): User data (userId, role, expiry) - BASE64 encoded, NOT encrypted
 *   - Signature (zzzzz): Header + Payload signed with secret key
 *
 * HOW AUTHENTICATION WORKS:
 * 1. User logs in -> Server creates JWT with userId & role, signs with secret key
 * 2. User stores JWT (in browser/Postman)
 * 3. Every API request includes: Authorization: Bearer <token>
 * 4. Gateway extracts token, validates signature, checks expiry
 * 5. If valid: forward request to microservice
 * 6. If invalid: return 401 Unauthorized
 *
 * WHY STATELESS? No session stored on server. Token IS the proof of identity.
 */
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    /**
     * Get the signing key from our secret string.
     * This key must be the SAME across all services.
     */
    private Key getSigningKey() {
        byte[] keyBytes = secret.getBytes();
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Validate a JWT token.
     * Returns true if: signature is valid AND token is not expired.
     * Returns false if: token is tampered, expired, or malformed.
     */
    public boolean isTokenValid(String token) {
        try {
            Claims claims = extractAllClaims(token);
            return !claims.getExpiration().before(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Extract all claims (payload data) from the token.
     * This decodes the middle part (yyyyy) of the JWT.
     */
    public Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * Get the username/userId from the token payload.
     */
    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    /**
     * Get the role (USER or ADMIN) from the token payload.
     */
    public String extractRole(String token) {
        return extractAllClaims(token).get("role", String.class);
    }
}
