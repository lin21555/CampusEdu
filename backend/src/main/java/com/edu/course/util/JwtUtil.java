package com.edu.course.util;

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
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类（jjwt 0.12 API）
 * - 签发：登录成功后生成 token，payload 含 userId / username / role
 * - 解析：JwtAuthenticationFilter 读 header 解析出 Authentication
 * - 默认 HS256，72 小时过期
 */
@Slf4j
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expire-hours}")
    private long expireHours;

    private SecretKey secretKey;

    @PostConstruct
    public void init() {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        log.info("JwtUtil 初始化完成，过期时间 {} 小时", expireHours);
    }

    /**
     * 签发 token
     */
    public String issue(Long userId, String username, String role) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("role", role);

        long now = System.currentTimeMillis();
        Date issuedAt = new Date(now);
        Date expiration = new Date(now + expireHours * 3600_000L);

        return Jwts.builder()
                .claims(claims)
                .subject(username)
                .issuedAt(issuedAt)
                .expiration(expiration)
                .signWith(secretKey)
                .compact();
    }

    /**
     * 解析 token，返回 Claims（失败抛 JwtException）
     */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 解析 token 中的 userId
     */
    public Long getUserId(String token) {
        Object v = parse(token).get("userId");
        return v == null ? null : Long.valueOf(v.toString());
    }

    /**
     * 解析 token 中的 role
     */
    public String getRole(String token) {
        Object v = parse(token).get("role");
        return v == null ? null : v.toString();
    }
}
