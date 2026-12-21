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
import java.util.Set;
import java.util.UUID;

/**
 * 登录会话服务：签发 JWT，并把 jti 写入 Redis 会话白名单。
 * <p>每个会话是一个 String key：auth:token:{jti}，TTL 与 JWT 有效期一致。
 * 同时用 Set key：auth:user:{userId} 保存该用户全部会话的 jti，供改密时注销其他会话。
 * 请求验签后必须能在 Redis 查到对应 jti；注销只删当前 jti，不影响同一用户的其他会话。
 */
@Component
public class UserTokenService {

    /** 会话白名单 key 前缀 */
    private static final String SESSION_KEY_PREFIX = "auth:token:";

    /** 用户会话索引 key 前缀，值为该用户全部 jti 的 Set */
    private static final String USER_SESSIONS_KEY_PREFIX = "auth:user:";

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private JwtProperties jwtProperties;

    /**
     * 签发 token 并登记会话白名单。
     *
     * @param userId  用户根表 id
     * @param channel 登录来源 WEB / MINI
     * @return JWT
     */
    public String createToken(Long userId, String channel) {
        String jti = UUID.randomUUID().toString().replace("-", "");
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("channel", channel);
        String token = JwtUtil.createJwt(jwtProperties.getSecret(), jwtProperties.getTtl(), claims, jti);

        Duration ttl = Duration.ofMillis(jwtProperties.getTtl());
        redisTemplate.opsForValue().set(sessionKey(jti), userId + ":" + channel, ttl);

        String userSessionsKey = userSessionsKey(userId);
        redisTemplate.opsForSet().add(userSessionsKey, jti);
        redisTemplate.expire(userSessionsKey, ttl);
        return token;
    }

    /**
     * 验签并校验 Redis 会话白名单。
     * <p>token 本身无效抛 JwtException；Redis 连接异常不吞掉，向上抛出由拦截器区分处理。
     *
     * @throws JwtException 缺少 token、签名非法、已过期、缺少会话信息或会话不在白名单
     */
    public Claims verifyToken(String token) {
        if (token == null || token.isBlank()) {
            throw new JwtException("缺少 token");
        }
        Claims claims = JwtUtil.parseJwt(jwtProperties.getSecret(), token);
        String jti = claims.get("jti", String.class);
        if (jti == null || jti.isBlank() || claims.get("userId") == null) {
            throw new JwtException("token 缺少会话信息");
        }
        if (!Boolean.TRUE.equals(redisTemplate.hasKey(sessionKey(jti)))) {
            throw new JwtException("会话已失效");
        }
        return claims;
    }

    /**
     * 删除当前 token 对应的会话，并同步从用户会话索引移除。
     *
     * @param userId 用户根表 id
     * @param jti 会话标识；为空时忽略
     */
    public void removeSession(Long userId, String jti) {
        if (jti == null || jti.isBlank()) {
            return;
        }
        redisTemplate.delete(sessionKey(jti));
        if (userId != null) {
            redisTemplate.opsForSet().remove(userSessionsKey(userId), jti);
        }
    }

    /**
     * 注销该用户除当前 jti 外的其他所有会话，用于修改密码。
     * <p>先查用户会话索引，再逐个删除其他会话的白名单 key。
     *
     * @param userId     用户根表 id
     * @param currentJti 当前会话 jti，保留不删
     */
    public void revokeOtherSessions(Long userId, String currentJti) {
        if (userId == null) {
            return;
        }
        String userSessionsKey = userSessionsKey(userId);
        Set<String> jtis = redisTemplate.opsForSet().members(userSessionsKey);
        if (jtis == null || jtis.isEmpty()) {
            return;
        }
        for (String jti : jtis) {
            if (jti.equals(currentJti)) {
                continue;
            }
            redisTemplate.delete(sessionKey(jti));
            redisTemplate.opsForSet().remove(userSessionsKey, jti);
        }
    }

    /**
     * 注销该用户的全部会话（用于合并后旧的小程序根）。
     * <p>先查用户会话索引，再逐个删除会话白名单 key，最后删除索引本身。
     *
     * @param userId 用户根表 id
     */
    public void revokeAllSessions(Long userId) {
        if (userId == null) {
            return;
        }
        String userSessionsKey = userSessionsKey(userId);
        Set<String> jtis = redisTemplate.opsForSet().members(userSessionsKey);
        if (jtis == null || jtis.isEmpty()) {
            return;
        }
        for (String jti : jtis) {
            redisTemplate.delete(sessionKey(jti));
        }
        redisTemplate.delete(userSessionsKey);
    }

    /** auth:token:{jti} */
    private String sessionKey(String jti) {
        return SESSION_KEY_PREFIX + jti;
    }

    /** auth:user:{userId} */
    private String userSessionsKey(Long userId) {
        return USER_SESSIONS_KEY_PREFIX + userId;
    }
}
