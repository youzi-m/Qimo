package com.qimo.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilTest {

    private static final String SECRET = "test-secret-key-for-jwt-util-0123456789";

    @Test
    void createAndParseTokenKeepsClaimsAndJti() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", 5L);
        claims.put("channel", "WEB");

        String token = JwtUtil.createJwt(SECRET, 60000L, claims, "jti-1");
        Claims parsed = JwtUtil.parseJwt(SECRET, token);

        assertEquals("jti-1", parsed.getId());
        assertEquals(5L, ((Number) parsed.get("userId")).longValue());
        assertEquals("WEB", parsed.get("channel"));
        assertNotNull(parsed.getExpiration());
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", 5L);
        String token = JwtUtil.createJwt(SECRET, 60000L, claims, "jti-1");

        assertThrows(JwtException.class,
                () -> JwtUtil.parseJwt("another-secret-key-01234567890123456789", token));
    }

    @Test
    void rejectsExpiredToken() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", 5L);
        String token = JwtUtil.createJwt(SECRET, -1000L, claims, "jti-1");

        assertThrows(ExpiredJwtException.class, () -> JwtUtil.parseJwt(SECRET, token));
    }
}
