package com.qimo.web;

import com.qimo.common.context.UserContext;
import com.qimo.service.auth.TokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 鉴权拦截器（FR-AUTH-04）。
 * <p>职责：取 {@code Authorization: Bearer <jwt>} → 验签 → 校验 Redis 会话 → 注入 userId。
 * <p>失效返回 HTTP 401 + {@code A0102}。
 * <p>注意：当前用户信息必须在 {@code afterCompletion} 里清理，否则线程复用会串号（《02-架构设计》4.6）。
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final TokenService tokenService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // TODO FR-AUTH-04：解析 token、校验 Redis 白名单、写入 UserContext，失败抛 A0102
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
