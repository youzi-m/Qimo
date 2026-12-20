package com.qimo.infra.oss;

import com.aliyun.oss.ClientException;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.OSSException;
import com.aliyun.oss.model.OSSObject;
import com.aliyun.oss.model.ObjectMetadata;
import com.qimo.common.constant.CodeEnum;
import com.qimo.common.exception.BaseException;
import com.qimo.common.properties.OssProperties;
import com.qimo.common.properties.StorageProperties;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

/**
 * 阿里云 OSS 存储。
 * 客户端懒加载：配置缺失不阻断启动，首次上传时报 A0500（与 WechatClient 行为对齐）。
 * 头像按 URL 管理，私有 DOCX 原文件按对象路径管理。
 */
@Slf4j
@Component
public class OssStorage {

    /** 用户上传头像的目录前缀，删除只清这个前缀下的对象（预置头像 static/avatar/ 不动） */
    private static final String AVATAR_PREFIX = "qimo/avatar/";

    /** 文档对象目录。 */
    private static final String DOCX_PREFIX = "qimo/docx/";

    private final OssProperties ossProperties;
    private final String publicBaseUrl;

    /** 懒加载的 OSS 客户端，进程内复用 */
    private volatile OSS ossClient;

    public OssStorage(OssProperties ossProperties, StorageProperties storageProperties) {
        this.ossProperties = ossProperties;
        String base = storageProperties.getPublicBaseUrl();
        this.publicBaseUrl = base.endsWith("/") ? base : base + "/";

        if (isConfigMissing()) {
            log.warn("OSS 配置缺失：请设置 qimo.oss.*（本地开发可暂不配置，上传头像会返回 A0500）");
        }
    }

    /**
     * 上传头像原图，key 为 qimo/avatar/{userId}_{timestamp}.{ext}，每次新对象不覆盖。
     *
     * @param userId      用户根 id，用于 key 防重
     * @param bytes       图片字节
     * @param ext         扩展名 jpg / png
     * @param contentType 图片 MIME
     * @return 可直接访问的完整 URL
     */
    public String uploadAvatar(Long userId, byte[] bytes, String ext, String contentType) {
        OSS client = client();
        // 上传头像到 OSS 存储，key 为 qimo/avatar/{userId}_{timestamp}.{ext}
        String key = AVATAR_PREFIX + userId + "_" + System.currentTimeMillis() + "." + ext;
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentType(contentType);
        metadata.setContentLength(bytes.length);
        client.putObject(ossProperties.getBucket(), key, new ByteArrayInputStream(bytes), metadata);
        return publicBaseUrl + key;
    }

    /**
     * 按 URL 尽力删除对象，只清 qimo/avatar/ 下的。
     * 失败只记日志不抛出，避免影响主流程（文档 §3.6：删除失败仅记日志）。
     */
    public void deleteByUrl(String url) {
        try {
            if (url == null || !url.startsWith(publicBaseUrl)) {
                return;
            }
            String key = url.substring(publicBaseUrl.length());
            if (!key.startsWith(AVATAR_PREFIX)) {
                return;
            }
            client().deleteObject(ossProperties.getBucket(), key);
        } catch (Exception ex) {
            log.warn("删除旧头像对象失败（已忽略）: 原因={}", ex.getMessage());
        }
    }

    /** 保存 DOCX 原文件，输入流由调用方关闭。 */
    public void putDocx(String fileKey, InputStream input, long fileSize) {
        ObjectMetadata metadata = new ObjectMetadata();
        metadata.setContentLength(fileSize);
        metadata.setContentType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        try {
            client().putObject(ossProperties.getBucket(), fileKey, input, metadata);
        } catch (RuntimeException ex) {
            log.error("上传 DOCX 到 OSS 失败，fileKey={}", fileKey, ex);
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        }
    }

    /** 清理本次多传的文档，删除失败时由 OSS 生命周期兜底。 */
    public void deleteDocxBestEffort(String fileKey) {
        if (fileKey == null || !fileKey.startsWith(DOCX_PREFIX)) {
            return;
        }
        try {
            client().deleteObject(ossProperties.getBucket(), fileKey);
        } catch (RuntimeException ex) {
            log.warn("删除 DOCX 失败，fileKey={}", fileKey, ex);
        }
    }

    /**
     * 按 fileKey 读取 DOCX 原始流。
     * 返回的流由调用方关闭，关闭流会释放 OSS 连接。
     */
    public InputStream getDocx(String fileKey) {
        if (fileKey == null || fileKey.isBlank()) {
            throw new BaseException(CodeEnum.NOT_FOUND, "任务文件不存在");
        }

        try {
            OSSObject object = client().getObject(ossProperties.getBucket(), fileKey);
            return object.getObjectContent();
        } catch (OSSException ex) {
            log.error("读取 OSS 文件失败，fileKey={}, errorCode={}", fileKey, ex.getErrorCode(), ex);
            if ("NoSuchKey".equals(ex.getErrorCode())) {
                throw new BaseException(CodeEnum.NOT_FOUND, "任务文件不存在");
            }
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        } catch (ClientException ex) {
            log.error("连接 OSS 失败，fileKey={}", fileKey, ex);
            throw new BaseException(CodeEnum.SYSTEM_ERROR);
        }
    }

    /** 取 OSS 客户端，首次使用时创建；配置缺失抛 A0500 */
    private synchronized OSS client() {
        if (ossClient == null) {
            if (isConfigMissing()) {
                log.error("OSS 配置缺失，无法执行上传");
                throw new BaseException(CodeEnum.SYSTEM_ERROR);
            }
            ossClient = new OSSClientBuilder().build(
                    ossProperties.getEndpoint(),
                    ossProperties.getAccessKeyId(),
                    ossProperties.getAccessKeySecret());
        }
        return ossClient;
    }

    private boolean isConfigMissing() {
        return isBlank(ossProperties.getEndpoint()) || isBlank(ossProperties.getAccessKeyId())
                || isBlank(ossProperties.getAccessKeySecret()) || isBlank(ossProperties.getBucket());
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    @PreDestroy
    public void shutdown() {
        if (ossClient != null) {
            ossClient.shutdown();
        }
    }
}
