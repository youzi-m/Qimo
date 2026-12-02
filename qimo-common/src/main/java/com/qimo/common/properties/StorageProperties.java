package com.qimo.common.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 对象存储配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "qimo.storage")
public class StorageProperties {

    /** OSS 公网域名，结尾带斜杠 */
    private String publicBaseUrl;

    /** 预设头像目录，结尾带斜杠 */
    private String presetAvatarPrefix = "static/avatar/";
}
