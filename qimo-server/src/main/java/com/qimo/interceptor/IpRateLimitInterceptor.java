package com.qimo.interceptor;

import com.qimo.common.properties.RateLimitProperties;
import com.qimo.infra.iprate.IpRateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 登录、注册、管理员登录、邮箱验证码（注册 / 修改邮箱）、生成绑定码、提交绑定码的 IP 维度限流。
 * <p>只匹配登录、注册、发注册邮箱验证码、管理员登录、生成绑定码、提交绑定码、发送修改邮箱验证码、提交修改邮箱八条路径；
 * 微信登录 /auth/wechat 暂不限流。
 * 按可信客户端 IP（经 Spring 的 forward-headers 处理后的 remoteAddr）计数，
 * 超限抛 BaseException(LIMIT_EXCEEDED)，由全局异常处理返回 A0401。
 */
@Component
public class IpRateLimitInterceptor implements HandlerInterceptor {

    private static final String LOGIN_SCENE = "login";
    private static final String REGISTER_SCENE = "register";
    private static final String ADMIN_LOGIN_SCENE = "admin-login";
    private static final String EMAIL_CODE_SCENE = "email-code";
    private static final String BIND_CODE_SCENE = "bind-code";
    private static final String BIND_SCENE = "bind";

    @Autowired
    private IpRateLimiter ipRateLimiter;

    @Autowired
    private RateLimitProperties rateLimitProperties;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) {
        // 只拦 Controller 方法，静态资源 / 错误页直接放行
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        String path = request.getServletPath();
        String ip = request.getRemoteAddr();
        switch (path) {
            case "/auth/login" -> ipRateLimiter.check(LOGIN_SCENE, ip,
                    rateLimitProperties.getLogin());
            case "/auth/register" -> ipRateLimiter.check(REGISTER_SCENE, ip,
                    rateLimitProperties.getRegister());
            case "/auth/email/code" -> ipRateLimiter.check(EMAIL_CODE_SCENE, ip,
                    rateLimitProperties.getEmailCode());
            case "/admin/login" -> ipRateLimiter.check(ADMIN_LOGIN_SCENE, ip,
                    rateLimitProperties.getAdminLogin());
            case "/users/bind-code" -> ipRateLimiter.check(BIND_CODE_SCENE, ip,
                    rateLimitProperties.getBindCode());
            case "/users/bind" -> ipRateLimiter.check(BIND_SCENE, ip,
                    rateLimitProperties.getBind());
            case "/users/email/code", "/users/email" -> ipRateLimiter.check(EMAIL_CODE_SCENE, ip,
                    rateLimitProperties.getEmailCode());
            default -> {
                return true;
            }
        }
        return true;
    }
}
