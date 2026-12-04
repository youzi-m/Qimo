package com.qimo.common.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 微信小程序配置，对应 application.yml 的 {@code qimo.wechat.*}。
 * secret 走环境变量，不入库、不进 Git。
 */
@Data
@Component
@ConfigurationProperties(prefix = "qimo.wechat")
public class WechatProperties {

    /** 小程序 appid */
    private String appid;

    /** 小程序 appsecret，生产环境必须由环境变量注入 */
    private String secret;
}
