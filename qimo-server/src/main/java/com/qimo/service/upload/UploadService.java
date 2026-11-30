package com.qimo.service.upload;

import com.qimo.pojo.vo.TaskStatusVO;
import com.qimo.pojo.vo.UploadVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 导入服务（FR-IMP-*）。
 * <p>后台执行分三段，避免长事务：短事务改状态 → 事务外解析 → 短事务写结果（《02-架构设计》4.1）。
 */
public interface UploadService {

    /** 上传文件并创建解析任务，2s 内返回（FR-IMP-01） */
    UploadVO submit(MultipartFile file, String questionType);

    /** 查询任务状态（FR-IMP-02） */
    TaskStatusVO getTask(Long taskId);

    /** 解析文档并入库（线程池内执行） */
    void parse(Long taskId);

    /** 状态置为进行中（短事务） */
    void markRunning(Long taskId);

    /** 更新进度（只更新状态，不逐题写库） */
    void updateProgress(Long taskId, Integer parsedCount);

    /** 状态置为成功并回填题库 id（短事务） */
    void markSuccess(Long taskId, Long libraryId, String message);

    /** 状态置为失败（短事务），必须落 error_code 与可读 error_msg */
    void markFailed(Long taskId, String errorCode, String errorMsg);

    /** 启动补偿：残留 RUNNING 置为 FAILED(SERVER_RESTART, 可重试) */
    void recoverOnStartup();
}
