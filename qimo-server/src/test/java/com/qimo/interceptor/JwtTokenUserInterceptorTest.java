package com.qimo.interceptor;

import com.qimo.common.context.UserContext;
import com.qimo.common.properties.JwtProperties;
import com.qimo.support.TokenService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.method.HandlerMethod;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtTokenUserInterceptorTest {

    private TokenService tokenService;
    private JwtTokenUserInterceptor interceptor;
    private HandlerMethod handler;

    @BeforeEach
    void setUp() {
        tokenService = mock(TokenService.class);
        JwtProperties properties = new JwtProperties();
        properties.setTokenName("token");

        interceptor = new JwtTokenUserInterceptor();
        ReflectionTestUtils.setField(interceptor, "tokenService", tokenService);
        ReflectionTestUtils.setField(interceptor, "jwtProperties", properties);
        handler = mock(HandlerMethod.class);
    }

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @Test
    void missingTokenReturns401() throws Exception {
        when(tokenService.verifyToken(null)).thenThrow(new JwtException("缺少 token"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean passed = interceptor.preHandle(request, response, handler);

        assertFalse(passed);
        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString(StandardCharsets.UTF_8).contains("\"code\":\"A0102\""));
    }

    @Test
    void redisFailureReturns503SystemError() throws Exception {
        when(tokenService.verifyToken("valid")).thenThrow(new RuntimeException("redis down"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("token", "valid");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean passed = interceptor.preHandle(request, response, handler);

        assertFalse(passed);
        assertEquals(503, response.getStatus());
        assertTrue(response.getContentAsString(StandardCharsets.UTF_8).contains("\"code\":\"A0500\""));
    }

    @Test
    void validTokenPopulatesContextAndAfterCompletionClearsIt() throws Exception {
        Claims claims = mock(Claims.class);
        when(claims.get("userId")).thenReturn(5L);
        when(claims.get("channel")).thenReturn("WEB");
        when(claims.get("jti", String.class)).thenReturn("jti-1");
        when(tokenService.verifyToken("valid")).thenReturn(claims);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("token", "valid");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean passed = interceptor.preHandle(request, response, handler);

        assertTrue(passed);
        assertEquals(5L, UserContext.getUserId());
        assertEquals("WEB", UserContext.getChannel());
        assertEquals("jti-1", UserContext.getTokenId());

        interceptor.afterCompletion(request, response, handler, null);
        assertNull(UserContext.getUserId());
        assertNull(UserContext.getChannel());
        assertNull(UserContext.getTokenId());
    }
}
