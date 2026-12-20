package com.qimo.interceptor;

import com.qimo.common.constant.TraceConstant;
import com.qimo.common.context.UserContext;
import com.qimo.common.constant.CodeEnum;
import com.qimo.common.properties.JwtProperties;
import com.qimo.infra.auth.UserTokenService;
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
 * 登录校验拦截器。
 * 取请求头里的 token 验签并校验 Redis 会话白名单，通过就把用户信息放进 UserContext，不通过返回 401。
 */
@Component
@Slf4j
public class JwtTokenUserInterceptor implements HandlerInterceptor {

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private UserTokenService userTokenService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        // 只拦 Controller 方法，静态资源之类直接放行
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        String token = request.getHeader(jwtProperties.getTokenName());

        try {
            Claims claims = userTokenService.verifyToken(token);
            Long userId = Long.valueOf(claims.get("userId").toString());

            // channel 标记登录来源（WEB / MINI）。老 token 没有这个字段时为 null，不报错
            Object channelClaim = claims.get("channel");
            String channel = channelClaim == null ? null : channelClaim.toString();
            String tokenId = claims.get("jti", String.class);

            log.debug("token 校验通过, userId={}, channel={}", userId, channel);
            UserContext.set(userId, channel, tokenId);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            // token 缺失、签名非法、已过期、缺少 jti 或会话不在白名单，统一按未登录处理
            log.warn("token 校验失败: {}", ex.getMessage());
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, CodeEnum.UNAUTHORIZED);
            return false;
        } catch (Exception ex) {
            // Redis 等鉴权基础设施异常，不能伪装成“登录已失效”
            log.error("鉴权基础设施异常", ex);
            writeError(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, CodeEnum.SYSTEM_ERROR);
            return false;
        }
    }

    /** 写标准 Result 响应体，前端能拿到 code、message 和 traceId */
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
        // 线程复用，必须清理，否则下一个请求会读到上一个用户的 id
        UserContext.clear();
    }
}
