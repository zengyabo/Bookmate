package com.bookmate.backend.util;

/**
 * JwtUtil - BookMate 后端组件
 */

import com.bookmate.backend.entity.BlacklistedTokenEntity;
import com.bookmate.backend.repository.BlacklistedTokenRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;

@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expiration;
    private final String secret;
    private final BlacklistedTokenRepository blacklistRepo;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.expiration}") long expiration,
                   BlacklistedTokenRepository blacklistRepo) {
        this.secret = secret;
        this.expiration = expiration;
        this.blacklistRepo = blacklistRepo;
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @PostConstruct
    private void validate() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                "JWT secret is not configured. Set 'jwt.secret' in application.yml");
        }
        if (expiration <= 0) {
            throw new IllegalStateException(
                "JWT expiration must be positive. Check 'jwt.expiration' in application.yml");
        }
    }

    public String generateToken(Long userId, String role) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .setSubject(userId.toString())
                .claim("role", role)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims validateToken(String token) {
        String hash = sha256(token);
        if (blacklistRepo.existsByTokenHash(hash)) {
            throw new JwtException("Token已被注销");
        }
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public void blacklistToken(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
            String hash = sha256(token);
            Instant expiresAt = claims.getExpiration().toInstant();
            // Only persist if token is not already expired
            if (expiresAt.isAfter(Instant.now())) {
                blacklistRepo.save(new BlacklistedTokenEntity(hash, expiresAt));
            }
        } catch (ExpiredJwtException e) {
            // Already expired, no need to blacklist
        } catch (JwtException ignored) {
            // Invalid token, silently ignore
        }
    }

    /** Purge expired blacklisted tokens every hour. */
    @Scheduled(fixedRate = 3_600_000)
    public void cleanupBlacklist() {
        blacklistRepo.deleteByExpiresAtBefore(Instant.now());
    }

    public Long getUserId(Claims claims) {
        return Long.parseLong(claims.getSubject());
    }

    public String getRole(Claims claims) {
        return claims.get("role", String.class);
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
