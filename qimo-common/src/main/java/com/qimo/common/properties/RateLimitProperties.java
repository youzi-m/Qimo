package com.qimo.common.properties;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 登录 / 注册 / 管理员登录 / 发送注册验证码 / 生成绑定码 / 提交绑定码的 IP 限流配置，对应 {@code qimo.rate-limit.*}。
 * <p>每个场景按「同一 IP 在 windowSeconds 内最多的请求次数」计数；超限返回 A0401。
 * 微信登录暂不限流。窗口从该 IP 第一次请求开始计算，过期后自动清零。
 */
@Data
@Component
@ConfigurationProperties(prefix = "qimo.rate-limit")
public class RateLimitProperties {

    /** 账号密码登录：默认 60 次 / 60 秒。 */
    private Bucket login = new Bucket(60, 60);

    /** 注册：默认 10 次 / 10 分钟。 */
    private Bucket register = new Bucket(10, 600);

    /** 管理员登录：默认 5 次 / 60 秒。 */
    private Bucket adminLogin = new Bucket(5, 60);

    /** 发送注册邮箱验证码：默认 20 次 / 10 分钟。 */
    private Bucket emailCode = new Bucket(20, 600);

    /** 生成绑定码：默认 10 次 / 60 秒。 */
    private Bucket bindCode = new Bucket(10, 60);

    /** 提交绑定码：默认 10 次 / 60 秒。 */
    private Bucket bind = new Bucket(10, 60);

    /** 单个场景的阈值与窗口。 */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Bucket {
        /** 窗口内允许的最大请求次数（含成功和失败）。 */
        private int limit;
        /** 固定窗口长度（秒）。 */
        private int windowSeconds;
    }
}
