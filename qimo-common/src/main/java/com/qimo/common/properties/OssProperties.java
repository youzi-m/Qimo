package com.qimo.common.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 阿里云 OSS 配置，对应 application.yml 的 {@code qimo.oss.*}。
 * 密钥走环境变量，不入库、不进 Git。
 */
@Data
@Component
@ConfigurationProperties(prefix = "qimo.oss")
public class OssProperties {

    /** OSS endpoint，如 oss-cn-hangzhou.aliyuncs.com */
    private String endpoint;

    /** AccessKey ID，环境变量注入 */
    private String accessKeyId;

    /** AccessKey Secret，环境变量注入 */
    private String accessKeySecret;

    /** bucket 名 */
    private String bucket;
}
