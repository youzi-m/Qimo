package com.qimo.interceptor;

import com.qimo.common.constant.TraceConstant;
import com.qimo.common.context.UserContext;
import com.qimo.common.constant.CodeEnum;
import com.qimo.common.properties.JwtProperties;
import com.qimo.common.util.JwtUtil;
import io.jsonwebtoken.Claims;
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
 * 登录校验拦截器。
 * 取请求头里的 token 验签，通过就把 userId 放进 UserContext，不通过返回 401。
 */
@Component
@Slf4j
public class JwtTokenUserInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtProperties jwtProperties;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        // 只拦 Controller 方法，静态资源之类直接放行
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        String token = request.getHeader(jwtProperties.getTokenName());

        try {
            Claims claims = JwtUtil.parseJwt(jwtProperties.getSecret(), token);
            Long userId = Long.valueOf(claims.get("userId").toString());

            // channel 标记登录来源（WEB / MINI）。老 token 没有这个字段时为 null，不报错
            Object channelClaim = claims.get("channel");
            String channel = channelClaim == null ? null : channelClaim.toString();

            log.debug("token 校验通过, userId={}, channel={}", userId, channel);
            UserContext.set(userId, channel);
            return true;
        } catch (Exception ex) {
            // 不打印 token 本身，只记失败原因
            log.warn("token 校验失败: {}", ex.getMessage());
            writeUnauthorized(response);
            return false;
        }
    }

    /** 返回 401，响应体格式和其他接口一致，前端能拿到 code 和 traceId */
    private void writeUnauthorized(HttpServletResponse response) throws Exception {
        String body = """
                {"code":"%s","message":"%s","data":null,"traceId":"%s"}"""
                .formatted(
                        CodeEnum.UNAUTHORIZED.getCode(),
                        CodeEnum.UNAUTHORIZED.getMessage(),
                        MDC.get(TraceConstant.MDC_KEY));

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(body);
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 线程复用，必须清理，否则下一个请求会读到上一个用户的 id
        UserContext.clear();
    }
}