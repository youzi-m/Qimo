package com.qimo.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 业务配置，对应 application.yaml 的 {@code qimo.*}。
 * <p>容量类配置见《00-需求规格》§8.2。
 */
@Data
@Component
@ConfigurationProperties(prefix = "qimo")
public class AppProperties {

    /** 上传限制 */
    private Upload upload = new Upload();

    /** 解析线程池 */
    private ImportPool importPool = new ImportPool();

    /** 对象存储 */
    private Storage storage = new Storage();

    /** 邮件 */
    private Mail mail = new Mail();

    /** 微信 */
    private Wechat wechat = new Wechat();

    @Data
    public static class Upload {
        /** 单文件大小上限（字节） */
        private long maxFileSize = 10L * 1024 * 1024;
        /** 单文件题目数上限 */
        private int maxQuestionCount = 1000;
        /** 单用户题库数上限 */
        private int maxLibraryCount = 200;
        /** 指纹去重窗口（小时） */
        private int dedupHours = 24;
    }

    @Data
    public static class ImportPool {
        private int corePoolSize = 1;
        private int maxPoolSize = 1;
        private int queueCapacity = 10;
        private long keepAliveSeconds = 60L;
    }

    @Data
    public static class Storage {
        /** local / oss */
        private String type = "local";
        private String endpoint;
        private String bucket;
        private String accessKeyId;
        private String accessKeySecret;
    }

    @Data
    public static class Mail {
        private boolean enabled = false;
        private String host;
        private int port = 465;
        private String username;
        private String password;
        private String to;
    }

    @Data
    public static class Wechat {
        private String appid;
        private String secret;
    }
}
