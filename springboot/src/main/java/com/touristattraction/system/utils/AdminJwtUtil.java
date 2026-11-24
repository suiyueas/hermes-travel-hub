package com.touristattraction.system.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/**
 * 管理员 JWT 工具类（独立于用户端 JwtUtil）
 */
@Slf4j
@Component
public class AdminJwtUtil {

    @Value("${jwt.admin-secret:dd3ae4c0ad1a7d3399ecdbb8c61a3da6a5382ba5ab7b28f040e3218437583f3d177b30f3902437ecb987bd8b69312a16}")
    private String secret;

    @Value("${jwt.admin-expiration:86400000}")
    private Long expiration;

    @Value("${jwt.admin-refresh-expiration:604800000}")
    private Long refreshExpiration;

    private SecretKey key;

    @PostConstruct
    public void init() {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(Long adminId, String username) {
        return buildToken(adminId, username, expiration, "access");
    }

    public String generateRefreshToken(Long adminId, String username) {
        return buildToken(adminId, username, refreshExpiration, "refresh");
    }

    private String buildToken(Long adminId, String username, Long expMs, String type) {
        Date now = new Date();
        return Jwts.builder()
                .subject(username)
                .claims(Map.of(
                        "adminId", adminId,
                        "type", type
                ))
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expMs))
                .signWith(key)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Long getAdminId(String token) {
        return parseToken(token).get("adminId", Long.class);
    }

    public String getUsername(String token) {
        return parseToken(token).getSubject();
    }

    public String getTokenType(String token) {
        return parseToken(token).get("type", String.class);
    }

    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            log.warn("Admin JWT 验证失败: {}", e.getMessage());
            return false;
        }
    }
}