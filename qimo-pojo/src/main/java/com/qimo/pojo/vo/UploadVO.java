package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 上传出参（《04-接口设计》4.1）。
 * <p>reused = true 时 libraryId 有值、taskId 为 null；反之亦然。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UploadVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 是否命中已有题库（24 小时内同文件为 true） */
    private Boolean reused;

    /** 任务 id，reused = false 时有值 */
    private Long taskId;

    /** 已有题库 id，reused = true 时有值 */
    private Long libraryId;
}
