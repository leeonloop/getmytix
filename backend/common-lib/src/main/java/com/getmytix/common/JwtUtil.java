package com.getmytix.common;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * Creates and verifies JWTs. WHY JWT instead of server sessions: each microservice
 * can verify a token on its own (shared secret) without calling user-service or
 * sharing a session store - services stay independently scalable and stateless.
 *
 * The secret comes from the JWT_SECRET environment variable. The default below is
 * ONLY for local dev so the project runs with zero setup; production must set a
 * long random JWT_SECRET (same value in every service) or tokens are forgeable.
 */
@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expiryMillis;

    public JwtUtil(@Value("${jwt.secret:${JWT_SECRET:getmytix-dev-only-secret-change-me-in-prod-0123456789}}") String secret,
                   @Value("${jwt.expiry-hours:24}") long expiryHours) {
        // HS256 needs a key of at least 256 bits; Keys.hmacShaKeyFor enforces that.
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiryMillis = expiryHours * 3_600_000L;
    }

    /** Subject = user id, plus email + role claims so services need no DB lookup. */
    public String generateToken(Long userId, String email, Role role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("email", email)
                .claim("role", role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expiryMillis)))
                .signWith(key)
                .compact();
    }

    /** Throws JwtException if the signature is wrong or the token has expired. */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
