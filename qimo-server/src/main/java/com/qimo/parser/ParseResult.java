package com.qimo.parser;

import com.qimo.pojo.dto.QuestionCandidateDTO;

import java.util.List;

/**
 * 解析结果。
 * <p>用记录类而不是 List，是为了以后加统计字段时不必再改接口签名。
 */
public record ParseResult(List<QuestionCandidateDTO> questions, int skipCount) {
}
