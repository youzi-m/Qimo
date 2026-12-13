package com.qimo.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** 查询进行中会话的返回。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActiveSessionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 会话 id */
    private Long sessionId;

    /** 题库 id */
    private Long libraryId;

    /** 题库名称 */
    private String libraryTitle;

    /** 出题顺序 */
    private String orderMode;

    /** 总题数 */
    private Integer total;

    /** 当前题号，第一道未作答的题 */
    private Integer currentPosition;
}
