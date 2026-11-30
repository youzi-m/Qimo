package com.qimo.infra.storage;

import org.springframework.stereotype.Component;

import java.io.InputStream;

/**
 * 阿里云 OSS 实现（EXT-03）。
 * <p>存储路径约定：docx 为 {@code qimo/docx/yyyy/MM/dd/{uuid}.docx}，头像为 {@code qimo/avatar/{userId}.jpg}。
 */
@Component
public class OssFileStorage implements FileStorage {

    @Override
    public String upload(String key, InputStream inputStream, long size) {
        // TODO EXT-03：上传失败 → 任务失败 + 告警
        throw new UnsupportedOperationException("OssFileStorage.upload 待实现");
    }

    @Override
    public InputStream download(String key) {
        throw new UnsupportedOperationException("OssFileStorage.download 待实现");
    }

    @Override
    public void delete(String key) {
        throw new UnsupportedOperationException("OssFileStorage.delete 待实现");
    }
}
