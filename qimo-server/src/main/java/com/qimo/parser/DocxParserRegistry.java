package com.qimo.parser;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.exception.BaseException;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 解析器注册表。
 * <p>Spring 启动时把容器里所有 {@link DocxQuestionParser} 注入进来，按题型建索引；
 * 执行任务时只查一次表，Worker 不需要知道有哪几种题型。
 */
@Component
public class DocxParserRegistry {

    /** 题型 → 解析器，启动后不再变化。 */
    private final Map<String, DocxQuestionParser> parsers;

    /** 启动时建索引；重复注册或未声明题型直接让应用启动失败。 */
    public DocxParserRegistry(List<DocxQuestionParser> implementations) {
        Map<String, DocxQuestionParser> index = new HashMap<>();
        for (DocxQuestionParser parser : implementations) {
            String type = parser.questionType();
            if (type == null || type.isBlank()) {
                throw new IllegalStateException("DOCX 解析器未声明题型：" + parser.getClass().getName());
            }
            if (index.putIfAbsent(type, parser) != null) {
                throw new IllegalStateException("DOCX 解析器重复注册题型：" + type);
            }
        }
        this.parsers = Map.copyOf(index);
    }

    /** 取对应题型的解析器；没有注册时返回 A0409。 */
    public DocxQuestionParser require(String questionType) {
        DocxQuestionParser parser = questionType == null ? null : parsers.get(questionType);
        if (parser == null) {
            throw new BaseException(CodeEnum.QUESTION_TYPE_UNSUPPORTED);
        }
        return parser;
    }
}
