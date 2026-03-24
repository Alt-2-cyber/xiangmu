package com.omnitrust.gateway.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类
 * 
 * 用于生成和验证 JWT token
 */
@Slf4j
public class JwtUtil {

    /**
     * 默认 Secret Key（仅用于开发测试）
     * 生产环境必须使用环境变量设置
     */
    public static final String DEFAULT_SECRET = 
            "omnitrust-default-secret-key-please-change-in-production-environment-256bits";

    /**
     * Token 有效期（默认 24 小时）
     */
    public static final long DEFAULT_EXPIRATION = 24 * 60 * 60 * 1000;

    /**
     * 生成 JWT Token
     * 
     * @param userId 用户 ID
     * @param role 用户角色
     * @param secret Secret Key
     * @return JWT Token
     */
    public static String generateToken(String userId, String role, String secret) {
        return generateToken(userId, role, secret, DEFAULT_EXPIRATION);
    }

    /**
     * 生成 JWT Token（自定义过期时间）
     * 
     * @param userId 用户 ID
     * @param role 用户角色
     * @param secret Secret Key
     * @param expirationMs 过期时间（毫秒）
     * @return JWT Token
     */
    public static String generateToken(String userId, String role, String secret, long expirationMs) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", role);

        return Jwts.builder()
                .subject(userId)
                .claims(claims)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(key)
                .compact();
    }

    /**
     * 验证 JWT Token
     * 
     * @param token JWT Token
     * @param secret Secret Key
     * @return Claims（包含用户信息）
     * @throws JwtException 如果 token 无效
     */
    public static Claims validateToken(String token, String secret) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 从 Token 中获取用户 ID
     * 
     * @param token JWT Token
     * @param secret Secret Key
     * @return 用户 ID
     */
    public static String getUserId(String token, String secret) {
        Claims claims = validateToken(token, secret);
        return claims.getSubject();
    }

    /**
     * 从 Token 中获取用户角色
     * 
     * @param token JWT Token
     * @param secret Secret Key
     * @return 用户角色
     */
    public static String getRole(String token, String secret) {
        Claims claims = validateToken(token, secret);
        return claims.get("role", String.class);
    }

    /**
     * 检查 Token 是否过期
     * 
     * @param token JWT Token
     * @param secret Secret Key
     * @return true 如果已过期
     */
    public static boolean isExpired(String token, String secret) {
        try {
            Claims claims = validateToken(token, secret);
            return claims.getExpiration().before(new Date());
        } catch (ExpiredJwtException e) {
            return true;
        }
    }

    /**
     * 生成随机 Secret Key
     * 
     * @return 随机 Secret Key（Base64 编码）
     */
    @SuppressWarnings("deprecation")
    public static String generateSecretKey() {
        SecretKey key = Keys.secretKeyFor(SignatureAlgorithm.HS256);
        return java.util.Base64.getEncoder().encodeToString(key.getEncoded());
    }

    /**
     * 主方法 - 用于测试和生成 token
     */
    public static void main(String[] args) {
        // 生成随机 Secret Key
        String randomSecret = generateSecretKey();
        System.out.println("随机生成的 Secret Key:");
        System.out.println(randomSecret);
        System.out.println();

        // 使用默认 Secret Key 生成测试 token
        String token = generateToken("user-001", "admin", DEFAULT_SECRET);
        System.out.println("测试 Token:");
        System.out.println(token);
        System.out.println();

        // 验证 token
        try {
            Claims claims = validateToken(token, DEFAULT_SECRET);
            System.out.println("Token 验证成功:");
            System.out.println("  用户 ID: " + claims.getSubject());
            System.out.println("  角色: " + claims.get("role"));
            System.out.println("  签发时间: " + claims.getIssuedAt());
            System.out.println("  过期时间: " + claims.getExpiration());
        } catch (JwtException e) {
            System.out.println("Token 验证失败: " + e.getMessage());
        }
    }
}
