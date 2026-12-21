package com.qimo.config;

import com.qimo.interceptor.JwtTokenUserInterceptor;
import com.qimo.interceptor.JwtTokenAdminInterceptor;
import com.qimo.interceptor.IpRateLimitInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 注册登录校验拦截器。
 */
@Configuration
@Slf4j
public class WebMvcConfiguration implements WebMvcConfigurer {

    @Autowired
    private JwtTokenUserInterceptor jwtTokenUserInterceptor;

    @Autowired
    private JwtTokenAdminInterceptor jwtTokenAdminInterceptor;

    @Autowired
    private IpRateLimitInterceptor ipRateLimitInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 登录 / 注册 / 发送注册验证码 / 管理员登录 / 绑定码生成与提交的 IP 限流，必须在进入 Controller 之前执行
        registry.addInterceptor(ipRateLimitInterceptor)
                .addPathPatterns("/auth/login", "/auth/register", "/auth/email/code", "/admin/login",
                        "/users/bind-code", "/users/bind", "/users/email/code", "/users/email");

        registry.addInterceptor(jwtTokenUserInterceptor)
                .addPathPatterns("/**")
                // 登录、注册、微信登录不需要 token；退出登录需要当前有效 token
                .excludePathPatterns("/auth/login", "/auth/register", "/auth/email/code", "/auth/wechat")
                // 管理端有独立的管理员拦截器，不能经过用户端鉴权
                .excludePathPatterns("/admin/**")
                // 错误转发路径，不排除的话 404 会变成 401
                .excludePathPatterns("/error")
                // 健康检查，容器探活不带 token
                .excludePathPatterns("/actuator/**");

        registry.addInterceptor(jwtTokenAdminInterceptor)
                .addPathPatterns("/admin/**")
                // 只放行登录；其余管理端接口全部由管理员拦截器校验
                .excludePathPatterns("/admin/login");
    }
}
