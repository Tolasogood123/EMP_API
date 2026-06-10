package com.ems.api.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration.ms}")
    private long expirationMs;

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    /** Create a JWT token for a logged-in user */
    public String generateToken(String username, String role, int userId) {
        return Jwts.builder()
                .subject(username)
                .claim("role",   role)
                .claim("userId", userId)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(signingKey())
                .compact();
    }

    /** Read username out of a token */
    public String getUsername(String token) {
        return parseClaims(token).getSubject();
    }

    /** Read role out of a token */
    public String getRole(String token) {
        return parseClaims(token).get("role", String.class);
    }

    /** Read userId out of a token */
    public int getUserId(String token) {
        return parseClaims(token).get("userId", Integer.class);
    }

    /** Returns true if token is valid and not expired */
    public boolean isValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
