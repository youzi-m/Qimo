package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 任务状态。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskStatusVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 任务状态：PENDING / RUNNING / SUCCESS / FAILED */
    private String status;

    /** 产出的题库 id，SUCCESS 时有值 */
    private Long libraryId;

    /** 成功导入的题数，SUCCESS 时有值 */
    private Integer importedCount;

    /** 结构不合格而跳过的题数，SUCCESS 时有值 */
    private Integer skipCount;

    /** 已导入题目中待补答案的题数，SUCCESS 时有值 */
    private Integer pendingAnswerCount;

    /** 失败码，FAILED 时有值 */
    private String errorCode;

    /** 失败原因（用户可读），FAILED 时有值 */
    private String errorMsg;
}
