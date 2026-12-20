package com.qimo.interceptor;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.constant.TraceConstant;
import com.qimo.common.context.AdminContext;
import com.qimo.common.properties.JwtProperties;
import com.qimo.infra.auth.AdminTokenService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 管理端登录校验拦截器。
 * 只接受管理员 token，与用户端拦截器使用不同的上下文和 Redis 白名单。
 */
@Component
@Slf4j
public class JwtTokenAdminInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private AdminTokenService adminTokenService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        String token = request.getHeader(jwtProperties.getTokenName());
        try {
            Claims claims = adminTokenService.verifyToken(token);
            Long adminId = Long.valueOf(claims.get("adminId").toString());
            String tokenId = claims.get("jti", String.class);
            AdminContext.set(adminId, tokenId);
            return true;
        } catch (AdminTokenService.NotAdminTokenException ex) {
            // 签名有效但不是管理员身份（如用户 token）：403 + A0304
            log.warn("非管理员 token 访问管理端: {}", ex.getMessage());
            writeError(response, HttpServletResponse.SC_FORBIDDEN, CodeEnum.ADMIN_REQUIRED);
            return false;
        } catch (JwtException | IllegalArgumentException ex) {
            // 缺少 token、签名非法、过期或会话不在白名单：统一按未登录处理
            log.warn("管理员 token 校验失败: {}", ex.getMessage());
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, CodeEnum.UNAUTHORIZED);
            return false;
        } catch (Exception ex) {
            // Redis 等鉴权基础设施异常，不能伪装成“登录已失效”
            log.error("管理员鉴权基础设施异常", ex);
            writeError(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, CodeEnum.SYSTEM_ERROR);
            return false;
        }
    }

    private void writeError(HttpServletResponse response, int status, CodeEnum codeEnum) throws Exception {
        String body = """
                {"code":"%s","message":"%s","data":null,"traceId":"%s"}"""
                .formatted(
                        codeEnum.getCode(),
                        codeEnum.getMessage(),
                        MDC.get(TraceConstant.MDC_KEY));

        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(body);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        AdminContext.clear();
    }
}
