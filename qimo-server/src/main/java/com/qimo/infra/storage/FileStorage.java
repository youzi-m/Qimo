package com.qimo.infra.storage;

import java.io.InputStream;

/**
 * 文件存储抽象。
 * <p>V1 存 docx 源文件与用户头像；实现见 {@link OssFileStorage}。
 * <p>源文件 24 小时后由对象存储生命周期规则自动删除，任务记录永久保留。
 */
public interface FileStorage {

    /**
     * 上传文件。
     *
     * @param key         存储路径，如 {@code qimo/docx/yyyy/MM/dd/{uuid}.docx}
     * @param inputStream 文件流
     * @param size        字节数
     * @return 存储路径（不返回 URL）
     */
    String upload(String key, InputStream inputStream, long size);

    /**
     * 读取文件。
     *
     * @param key 存储路径
     * @return 文件流
     */
    InputStream download(String key);

    /**
     * 删除文件。
     *
     * @param key 存储路径
     */
    void delete(String key);
}
