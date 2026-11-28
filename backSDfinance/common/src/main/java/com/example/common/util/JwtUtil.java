package com.example.common.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * Utilitaire JWT partagé par tous les microservices.
 *
 * Le secret est lu dans la propriété {@code jwt.secret} (variable d'environnement JWT_SECRET).
 * Il n'y a volontairement AUCUNE valeur par défaut : un service mal configuré doit refuser
 * de démarrer plutôt que de signer des jetons avec un secret connu de tous.
 */
@Component
public class JwtUtil {

    /** HS256 exige une clé d'au moins 256 bits. */
    static final int MIN_SECRET_BYTES = 32;

    private final Key key;
    private final long jwtExpirationMs;

    public JwtUtil(Environment env) {
        String secret = env.getProperty("jwt.secret");
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "La propriété jwt.secret est absente : définissez la variable d'environnement JWT_SECRET (voir backSDfinance/.env.example).");
        }
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET doit contenir au moins " + MIN_SECRET_BYTES + " caractères.");
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
        this.jwtExpirationMs = Long.parseLong(env.getProperty("jwt.expirationMs", "86400000")); // 24 h
    }

    public String generateToken(String username, String role, List<Long> groupeIds) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtExpirationMs);
        return Jwts.builder()
                .setSubject(username)
                .claim("role", role)
                .claim("groupeIds", groupeIds)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public String getUsernameFromToken(String token) {
        return getClaims(token).getSubject();
    }

    public String getRoleFromToken(String token) {
        return getClaims(token).get("role", String.class);
    }

    public List<Long> getGroupeIdsFromToken(String token) {
        Object rawGroupeIds = getClaims(token).get("groupeIds");
        if (rawGroupeIds instanceof List<?> list) {
            return list.stream()
                    .filter(Objects::nonNull)
                    .map(item -> ((Number) item).longValue())
                    .toList();
        }
        return Collections.emptyList();
    }

    private Claims getClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public boolean validateToken(String token) {
        try {
            getClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
