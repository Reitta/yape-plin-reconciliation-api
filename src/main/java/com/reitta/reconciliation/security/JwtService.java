package com.reitta.reconciliation.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private static final Duration TOKEN_LIFETIME = Duration.ofHours(24);

    private final SecretKey signingKey;
    private final JwtParser parser;

    public JwtService(@Value("${app.security.jwt.secret}") String secret) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secret.isBlank() || keyBytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET debe contener al menos 32 bytes.");
        }
        signingKey = new SecretKeySpec(keyBytes, "HmacSHA256");
        parser = Jwts.parser().verifyWith(signingKey).build();
    }

    public String issueToken(String ruc) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(ruc)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(TOKEN_LIFETIME)))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public String readMerchantRuc(String token) {
        Jws<Claims> signed = parser.parseSignedClaims(token);
        if (!Jwts.SIG.HS256.getId().equals(signed.getHeader().getAlgorithm())) {
            throw new JwtException("El algoritmo del token es inválido.");
        }
        Claims claims = signed.getPayload();
        String ruc = claims.getSubject();
        if (claims.getExpiration() == null || ruc == null || !ruc.matches("[0-9]{11}")) {
            throw new JwtException("El token no contiene un comercio o vencimiento válido.");
        }
        return ruc;
    }

    public long expiresInSeconds() {
        return TOKEN_LIFETIME.toSeconds();
    }
}
