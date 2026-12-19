package com.qimo.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/**
 * JWT 生成与解析工具（jjwt 0.12.x）。
 * <p>纯技术设施，不含业务概念；会话白名单由 UserTokenService / AdminTokenService 负责。
 */
public final class JwtUtil {

    private JwtUtil() {
    }

    private static SecretKey key(String secret) {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 token。
     *
     * @param secret   签名密钥
     * @param ttlMillis 有效期（毫秒）
     * @param claims   自定义载荷，如 {"userId": 1}
     * @param jti      会话标识，写入标准 jti 载荷并用于 Redis 会话白名单
     */
    public static String createJwt(String secret, long ttlMillis, Map<String, Object> claims, String jti) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claims(claims) // 自定义载荷
                .id(jti) // 会话白名单键
                .issuedAt(new Date(now)) // 签发时间
                .expiration(new Date(now + ttlMillis)) // 过期时间
                .signWith(key(secret)) // 签名密钥
                .compact(); // 压缩为字符串
    }

    /**
     * 解析并验签。
     *
     * @throws io.jsonwebtoken.JwtException 签名不合法或已过期
     */
    public static Claims parseJwt(String secret, String token) {
        return Jwts.parser()
                .verifyWith(key(secret))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
