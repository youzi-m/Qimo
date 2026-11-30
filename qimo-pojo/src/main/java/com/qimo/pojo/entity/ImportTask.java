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
 * 上传任务表 import_task（《03-数据库设计》二.4）。
 * <p>状态机见《00-需求规格》6.5：PENDING → RUNNING → SUCCESS / FAILED，进入终态不可变更。
 * <p>该表无 update_time 字段，记录永久保留。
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

    /** 任务状态，见 TaskStatusEnum：0 待处理 1 进行中 2 成功 3 失败 */
    private Integer status;

    /** 产出的题库 id，成功后回填，删库后置空 */
    private Long libraryId;

    /** 失败码 */
    private String errorCode;

    /** 失败原因（用户可读） */
    private String errorMsg;

    /** 创建时间 */
    private LocalDateTime createTime;
}
