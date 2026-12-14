package com.qimo.pojo.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/** 重做错题入参。 */
@Data
public class WrongRedoDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 题库 id */
    @NotNull(message = "题库 id 不能为空")
    private Long libraryId;

    /** 来源会话 id；传了表示结果页入口，不传表示错题本入口 */
    private Long sessionId;

    /** 出题顺序：SEQUENTIAL / RANDOM；不传默认顺序 */
    private String orderMode;
}
