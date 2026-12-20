package com.qimo.common.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 注册邮箱验证码配置，对应 {@code qimo.email-code.*}。
 */
@Data
@Component
@ConfigurationProperties(prefix = "qimo.email-code")
public class EmailCodeProperties {

    /** 验证码有效期（秒），默认 5 分钟 */
    private int ttlSeconds = 300;

    /** 同一邮箱两次发送的最小间隔（秒），默认 60 秒 */
    private int resendIntervalSeconds = 60;

    /** 同一邮箱每日最多发送次数 */
    private int dailyLimitPerEmail = 10;
}
