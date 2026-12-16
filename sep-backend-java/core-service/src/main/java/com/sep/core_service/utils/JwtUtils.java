package com.sep.core_service.utils;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtUtils {

    private final Key key;
    private final long expirationMs;

    public JwtUtils(
            @Value("${app.jwt.secret}") String secretKey,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs) {
        if (secretKey == null || secretKey.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 bytes (256 bits) long!");
        }
        this.key = Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    public String generateToken(String username) {
        return generateToken(username, null, Collections.emptyList(), 0);
    }

    public String generateToken(String username, UUID userId, Collection<String> roles, int tokenVersion) {
        var builder = Jwts.builder()
                .setSubject(username)
                .claim("ver", tokenVersion)
                .claim("roles", roles != null ? List.copyOf(roles) : List.of())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(key, SignatureAlgorithm.HS256);

        if (userId != null) {
            builder.claim("uid", userId.toString());
        }
        return builder.compact();
    }

    public Optional<Claims> parseClaimsSafe(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public String extractUsername(String token) {
        return parseClaimsSafe(token).map(Claims::getSubject).orElse(null);
    }

    public Integer extractTokenVersion(Claims claims) {
        Object ver = claims.get("ver");
        if (ver instanceof Number num) {
            return num.intValue();
        }
        return 0;
    }

    public boolean validateToken(String token) {
        return parseClaimsSafe(token).isPresent();
    }
}
