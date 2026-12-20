package com.example.pdm.security;

import com.example.pdm.config.JwtProperties;
import com.example.pdm.entity.Role;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/** Creates and verifies signed JWTs (HMAC-SHA256). The secret comes from the JWT_SECRET env variable. */
@Service
public class JwtService {

    private final SecretKey key;
    private final long expirationMs;

    public JwtService(JwtProperties props) {
        byte[] secretBytes = props.secret() == null ? new byte[0] : props.secret().getBytes(StandardCharsets.UTF_8);
        // HS256 needs a key of at least 256 bits (32 bytes); fail fast at startup instead of at first login.
        if (secretBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be set and be at least 32 characters long");
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
        this.expirationMs = props.expirationMs();
    }

    public String generateToken(String username, Role role) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(username)
                .claim("role", role.name())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expirationMs))
                .signWith(key)
                .compact();
    }

    /** Verifies signature and expiry, then returns the username. Throws JwtException if the token is invalid. */
    public String extractUsername(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    public long getExpirationMs() {
        return expirationMs;
    }
}
