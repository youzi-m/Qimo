package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 任务状态出参（《04-接口设计》4.2）。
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

    /** 失败码，FAILED 时有值 */
    private String errorCode;

    /** 失败原因（用户可读），FAILED 时有值 */
    private String errorMsg;
}
