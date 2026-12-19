package com.qimo.common.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置，对应 application.yml 的 {@code qimo.jwt.*}。
 * 密钥走环境变量，不入库、不进 Git。
 */
@Data
@Component
@ConfigurationProperties(prefix = "qimo.jwt")
public class JwtProperties {

    /** 签名密钥，生产环境必须由环境变量注入 */
    private String secret;

    /** 有效期（毫秒），默认 7 天 */
    private long ttl = 604800000L;

    /** 管理员 token 有效期（毫秒），默认 24 小时 */
    private long adminTtl = 86400000L;

    /** 请求头名称 */
    private String tokenName = "token";
}
