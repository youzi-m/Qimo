package com.qimo.parser;

import com.qimo.parser.ParseResult;

import java.io.InputStream;

/**
 * 每种可导入题型的解析器。
 * <p>题型由实现类自己声明，Worker 只按 `questionType` 查表，不为某一种题型写分支；
 * 以后接入填空题，只需新增一个实现并注册为 Spring Bean。
 * <p>解析器不查数据库、不改任务状态，只负责把文件流变成候选题列表。
 */
public interface DocxQuestionParser {

    /** 返回本解析器负责的题型，取值与 import_task.question_type 一致，例如 choice。 */
    String questionType();

    /** 解析文件流并返回候选题，输入流由调用方关闭。 */
    ParseResult parse(InputStream in);
}
