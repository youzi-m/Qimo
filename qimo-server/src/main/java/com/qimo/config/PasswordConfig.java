package com.qimo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 密码加密配置。
 * 只引入 spring-security-crypto，不会带来登录页和过滤器链。
 */
@Configuration
public class PasswordConfig {

    /** strength=10 约 100ms 一次，安全性和响应速度的平衡点 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }
}