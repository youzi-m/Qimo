package com.qimo.config;

import com.qimo.interceptor.JwtTokenUserInterceptor;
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

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtTokenUserInterceptor)
                .addPathPatterns("/**")
                // 登录、注册、微信登录不需要 token；退出登录需要当前有效 token
                .excludePathPatterns("/auth/login", "/auth/register", "/auth/wechat")
                // 错误转发路径，不排除的话 404 会变成 401
                .excludePathPatterns("/error")
                // 健康检查，容器探活不带 token
                .excludePathPatterns("/actuator/**");
    }
}
