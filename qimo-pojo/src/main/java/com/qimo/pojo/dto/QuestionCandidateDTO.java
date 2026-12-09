package com.qimo.pojo.dto;

import com.qimo.pojo.vo.OptionVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 解析器切出的候选题：尚未校验、尚未入库。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuestionCandidateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 起始段落序号，用于定位解析问题 */
    private int firstLine;

    /** 题干，不含选项 */
    private String stem;

    /** 选项，按原文顺序保存，允许重复字母，交给校验环节处理 */
    private List<OptionVO> options;

    /** 原始答案，未统一大小写、顺序和分隔符 */
    private String rawAnswer;

    /** 解析，可能为空 */
    private String analysis;
}
