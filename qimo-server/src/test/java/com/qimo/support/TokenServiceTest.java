package com.qimo.support;

import com.qimo.common.properties.JwtProperties;
import com.qimo.common.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TokenServiceTest {

    private static final String SECRET = "test-secret-key-for-token-service-0123456789";
    private static final long TTL = 60000L;

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;
    private SetOperations<String, String> setOperations;
    private TokenService tokenService;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        setOperations = mock(SetOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(redisTemplate.opsForSet()).thenReturn(setOperations);

        JwtProperties properties = new JwtProperties();
        properties.setSecret(SECRET);
        properties.setTtl(TTL);

        tokenService = new TokenService();
        ReflectionTestUtils.setField(tokenService, "redisTemplate", redisTemplate);
        ReflectionTestUtils.setField(tokenService, "jwtProperties", properties);
    }

    @Test
    void createTokenStoresWhitelistWithSameJtiAndTtl() {
        String token = tokenService.createToken(7L, "WEB");

        Claims claims = JwtUtil.parseJwt(SECRET, token);
        String jti = claims.get("jti", String.class);
        assertNotNull(jti);
        assertEquals(jti, claims.getId());
        assertEquals(7L, ((Number) claims.get("userId")).longValue());
        assertEquals("WEB", claims.get("channel"));
        verify(valueOperations).set(eq("auth:token:" + jti), eq("7:WEB"),
                eq(Duration.ofMillis(TTL)));
        verify(setOperations).add("auth:user:7", jti);
        verify(redisTemplate).expire("auth:user:7", Duration.ofMillis(TTL));
    }

    @Test
    void verifyTokenRejectsMissingTokenWithoutTouchingRedis() {
        assertThrows(JwtException.class, () -> tokenService.verifyToken(null));
        verifyNoInteractions(redisTemplate);
    }

    @Test
    void verifyTokenRejectsWhitelistMiss() {
        String token = tokenService.createToken(7L, "MINI");
        String jti = JwtUtil.parseJwt(SECRET, token).get("jti", String.class);
        when(redisTemplate.hasKey("auth:token:" + jti)).thenReturn(false);

        assertThrows(JwtException.class, () -> tokenService.verifyToken(token));
    }

    @Test
    void verifyTokenReturnsClaimsWhenWhitelisted() {
        String token = tokenService.createToken(7L, "MINI");
        String jti = JwtUtil.parseJwt(SECRET, token).get("jti", String.class);
        when(redisTemplate.hasKey("auth:token:" + jti)).thenReturn(true);

        Claims claims = tokenService.verifyToken(token);

        assertEquals(jti, claims.get("jti", String.class));
    }

    @Test
    void removeSessionDeletesWhitelistKey() {
        tokenService.removeSession(7L, "jti-1");

        verify(redisTemplate).delete("auth:token:jti-1");
        verify(setOperations).remove("auth:user:7", "jti-1");
    }

    @Test
    void revokeOtherSessionsKeepsCurrentAndDeletesOthers() {
        when(setOperations.members("auth:user:7"))
                .thenReturn(Set.of("jti-1", "jti-2", "jti-3"));

        tokenService.revokeOtherSessions(7L, "jti-2");

        verify(redisTemplate).delete("auth:token:jti-1");
        verify(redisTemplate).delete("auth:token:jti-3");
        verify(redisTemplate, never()).delete("auth:token:jti-2");
        verify(setOperations).remove("auth:user:7", "jti-1");
        verify(setOperations).remove("auth:user:7", "jti-3");
        verify(setOperations, never()).remove("auth:user:7", "jti-2");
    }
}
