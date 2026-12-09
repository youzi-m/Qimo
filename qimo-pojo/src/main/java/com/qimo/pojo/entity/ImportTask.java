package com.qimo.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 上传任务表。
 * 状态机：PENDING → RUNNING → SUCCESS / FAILED，进入终态不可变更。
 * <p>任务记录永久保留，更新时间由数据库维护。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("import_task")
public class ImportTask implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 发起用户 id */
    private Long userId;

    /** 原始文件名 */
    private String fileName;

    /** 对象存储路径（不存 URL） */
    private String fileKey;

    /** 文件 SHA-256 指纹，24 小时去重用 */
    private String fileHash;

    /** 文档题型，取值见 QuestionTypeConstant：choice / fill */
    private String questionType;

    /** 任务状态，见 TaskStatusEnum：0 待处理 1 进行中 2 成功 3 失败 */
    private Integer status;

    /** 产出的题库 id，成功后回填，删库后置空 */
    private Long libraryId;

    /** 成功导入的题数 */
    private Integer importedCount;

    /** 因题型不符被过滤、未写入 question 的题块数 */
    private Integer skipCount;

    /** 已导入题目中待补答案的题数 */
    private Integer pendingAnswerCount;

    /** Worker 领取任务的时间 */
    private LocalDateTime startTime;

    /** 成功或失败的时间 */
    private LocalDateTime finishTime;

    /** 最后更新时间，由数据库维护 */
    private LocalDateTime updateTime;

    /** 失败码 */
    private String errorCode;

    /** 失败原因（用户可读） */
    private String errorMsg;

    /** 创建时间 */
    private LocalDateTime createTime;
}
