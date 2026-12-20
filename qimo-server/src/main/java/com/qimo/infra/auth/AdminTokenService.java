package com.qimo.infra.auth;

import com.qimo.common.properties.JwtProperties;
import com.qimo.common.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 管理员会话服务：签发管理员 JWT，并在 Redis 中保存独立的管理员会话白名单。
 * <p>与用户端的 auth:token: / auth:user: 前缀完全隔离，管理员 id 与用户 id 不会串用。
 */
@Component
public class AdminTokenService {

    /** 管理员 token 的唯一角色值 */
    public static final String ROLE_ADMIN = "ADMIN";

    /** 管理员会话白名单 key 前缀 */
    private static final String SESSION_KEY_PREFIX = "auth:admin:token:";

    /** 管理员全部会话索引 key 前缀，值为该管理员全部 jti 的 Set */
    private static final String ADMIN_SESSIONS_KEY_PREFIX = "auth:admin:user:";

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private JwtProperties jwtProperties;

    /**
     * 签发管理员 token 并登记 Redis 会话白名单。
     * 载荷只包含 adminId、role、jti、exp，不包含用户端的 userId。
     */
    public String createToken(Long adminId) {
        String jti = UUID.randomUUID().toString().replace("-", "");
        Map<String, Object> claims = new HashMap<>();
        claims.put("adminId", adminId);
        claims.put("role", ROLE_ADMIN);

        long ttlMillis = jwtProperties.getAdminTtl();
        String token = JwtUtil.createJwt(jwtProperties.getSecret(), ttlMillis, claims, jti);

        Duration ttl = Duration.ofMillis(ttlMillis);
        redisTemplate.opsForValue().set(sessionKey(jti), adminId + ":" + ROLE_ADMIN, ttl);

        String sessionsKey = adminSessionsKey(adminId);
        redisTemplate.opsForSet().add(sessionsKey, jti);
        redisTemplate.expire(sessionsKey, ttl);
        return token;
    }

    /**
     * 验签并校验管理员身份与 Redis 会话白名单。
     *
     * @throws NotAdminTokenException 签名有效但不是管理员 token（如用户 token）
     * @throws JwtException           token 缺失、签名非法、已过期或会话不在白名单
     */
    public Claims verifyToken(String token) {
        if (token == null || token.isBlank()) {
            throw new JwtException("缺少 token");
        }

        Claims claims = JwtUtil.parseJwt(jwtProperties.getSecret(), token);
        String jti = claims.get("jti", String.class);
        Object adminId = claims.get("adminId");
        Object role = claims.get("role");

        if (jti == null || jti.isBlank() || adminId == null || !ROLE_ADMIN.equals(role)) {
            throw new NotAdminTokenException("token 不是管理员会话");
        }

        if (!Boolean.TRUE.equals(redisTemplate.hasKey(sessionKey(jti)))) {
            throw new JwtException("会话已失效");
        }
        return claims;
    }

    /**
     * 注销当前管理员会话：删除白名单 key，并从该管理员会话索引移除。
     */
    public void removeSession(Long adminId, String jti) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        redisTemplate.delete(sessionKey(jti));
        if (adminId != null) {
            redisTemplate.opsForSet().remove(adminSessionsKey(adminId), jti);
        }
    }

    /** auth:admin:token:{jti} */
    private String sessionKey(String jti) {
        return SESSION_KEY_PREFIX + jti;
    }

    /** auth:admin:user:{adminId} */
    private String adminSessionsKey(Long adminId) {
        return ADMIN_SESSIONS_KEY_PREFIX + adminId;
    }

    /**
     * 签名有效、但不是管理员 token。单独区分，便于拦截器返回 403 + A0304。
     */
    public static class NotAdminTokenException extends JwtException {

        private static final long serialVersionUID = 1L;

        public NotAdminTokenException(String message) {
            super(message);
        }
    }
}
