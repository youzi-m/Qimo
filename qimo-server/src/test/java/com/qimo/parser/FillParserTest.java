package com.qimo.parser;

import com.qimo.common.exception.BaseException;
import com.qimo.common.util.FillAnswerUtil;
import com.qimo.pojo.dto.QuestionCandidateDTO;
import org.apache.poi.xwpf.usermodel.UnderlinePatterns;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FillParserTest {

    private final FillParser parser = new FillParser();

    private ParseResult parse(String fileName) throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/parser/" + fileName)) {
            assertNotNull(in, "缺少测试样例: " + fileName);
            return parser.parse(in);
        }
    }

    private ParseResult parse(XWPFDocument document) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        document.write(out);
        return parser.parse(new ByteArrayInputStream(out.toByteArray()));
    }

    @Test
    void parsesBasicUnderscoreBlanksAndAnswerLines() throws Exception {
        ParseResult result = parse("填空01-合规-基础空位与答案.docx");
        List<QuestionCandidateDTO> questions = result.questions();

        assertEquals(6, questions.size());
        assertEquals(0, result.skipCount());
        assertEquals(Arrays.asList("北京", "7|12", "山东|山西", "红|绿|蓝", "上海", "上海"),
                questions.stream().map(QuestionCandidateDTO::getRawAnswer).toList());

        // 答案行 + 解析行
        assertEquals("中华人民共和国首都是 ______。", questions.get(0).getStem());
        assertEquals("常识题。", questions.get(0).getAnalysis());

        // 全角分号、竖线、以及下划线多空答案
        assertEquals("一周有 ______ 天，一年有 ______ 个月。", questions.get(1).getStem());
        assertEquals("三原色是 ______、______、______。", questions.get(3).getStem());

        // 括号不再参与空位 / 答案识别：题干原样保留，只认下划线
        assertEquals("中国的首都是（北京），最大的城市是 ______。", questions.get(4).getStem());
        assertEquals("甲是（北京），乙是 ______。", questions.get(5).getStem());

        for (QuestionCandidateDTO question : questions) {
            assertTrue(question.getOptions().isEmpty());
        }
    }

    @Test
    void parsesPartialAnswersParenthesesAsPlainTextAndCase() throws Exception {
        ParseResult result = parse("填空02-合规-特殊空位与待补.docx");
        List<QuestionCandidateDTO> questions = result.questions();

        assertEquals(10, questions.size());
        assertEquals(Arrays.asList("12|", "|上海", "Not Found", null, null, "1/2", "X", "Y",
                        "Hello, world", "函数 f(x)"),
                questions.stream().map(QuestionCandidateDTO::getRawAnswer).toList());

        assertEquals("一年有 ______ 个月，______ 个季节。", questions.get(0).getStem());
        assertEquals("HTTP 状态码 404 的含义是 ______。", questions.get(2).getStem());
        // 题干里的普通括号不再算空位，也不影响下划线空位
        assertEquals("题目里的括号（说明）不是空位：______。", questions.get(6).getStem());
        assertEquals("带括号的文字（A）与下划线 ______ 同时存在。", questions.get(7).getStem());
        // 逗号 / 括号可以出现在答案行里；大小写原样保留
        assertEquals("Not Found", questions.get(2).getRawAnswer());
        assertEquals("Hello, world", questions.get(8).getRawAnswer());
        assertEquals("函数 f(x)", questions.get(9).getRawAnswer());
        assertNull(questions.get(3).getRawAnswer());
        assertNull(questions.get(4).getRawAnswer());

        for (QuestionCandidateDTO question : questions) {
            assertTrue(question.getOptions().isEmpty());
        }
    }

    @Test
    void parsesRedWordUnderlinedAndLiteralUnderscoreInlineAnswers() throws Exception {
        ParseResult result = parse("填空13-合规-颜色与下划线内联.docx");
        List<QuestionCandidateDTO> questions = result.questions();

        assertEquals(8, questions.size());
        assertEquals(1, result.skipCount()); // 只有红字、没有下划线或空位的题目被跳过
        assertEquals(Arrays.asList("阻塞", "阻塞", "阻塞", "甲|乙",
                        null, "阻塞", "A|B", "甲|乙"),
                questions.stream().map(QuestionCandidateDTO::getRawAnswer).toList());
        assertEquals("不可能直接从______状态转换到执行状态。", questions.get(0).getStem());
        assertEquals("不可能直接从______状态转换到执行状态。", questions.get(1).getStem());
        assertEquals("不可能直接从______状态转换到执行状态。", questions.get(2).getStem());
        // 黑字连接词受旧版启发式保护：仍是两个空，由答案行补齐
        assertEquals("甲___和___乙。", questions.get(3).getStem());
        // 红字连接词不再代替答案标记，仍保留为两个待填空位
        assertEquals("连词___和___表示并列。", questions.get(4).getStem());
        // Word 下划线 + 字面下划线同时出现，只算一个空
        assertEquals("不可能直接从______状态转换到执行状态。", questions.get(5).getStem());
        // 旧版顿号拆多空
        assertEquals("请填写______、______。", questions.get(6).getStem());
        // 黑字中间含句读标点 → 不配对
        assertEquals("甲___。___乙。", questions.get(7).getStem());
    }

    @Test
    void fillInlineAnswerUsesUnderlineAndIgnoresRedOnly() throws Exception {
        try (XWPFDocument document = new XWPFDocument()) {
            XWPFParagraph redOnly = document.createParagraph();
            redOnly.createRun().setText("1. 这是一道只有红字标记、没有填空标记的说明题：");
            XWPFRun red = redOnly.createRun();
            red.setText("红字答案");
            red.setColor("FF0000");
            redOnly.createRun().setText("。");

            XWPFParagraph underlineOnly = document.createParagraph();
            underlineOnly.createRun().setText("2. 纯下划线答案：");
            XWPFRun underline = underlineOnly.createRun();
            underline.setText("甲");
            underline.setUnderline(UnderlinePatterns.SINGLE);
            underlineOnly.createRun().setText("。");

            XWPFParagraph redAndUnderline = document.createParagraph();
            redAndUnderline.createRun().setText("3. 红字加下划线答案：");
            XWPFRun combined = redAndUnderline.createRun();
            combined.setText("乙");
            combined.setColor("FF0000");
            combined.setUnderline(UnderlinePatterns.SINGLE);
            redAndUnderline.createRun().setText("。");

            ParseResult result = parse(document);
            assertEquals(1, result.skipCount());
            assertEquals(Arrays.asList("甲", "乙"),
                    result.questions().stream().map(QuestionCandidateDTO::getRawAnswer).toList());
            assertEquals(Arrays.asList("纯下划线答案：______。", "红字加下划线答案：______。"),
                    result.questions().stream().map(QuestionCandidateDTO::getStem).toList());
        }
    }

    @Test
    void recognizesKnowledgePointHeadingWithoutFollowingQuestionNumber() throws Exception {
        try (XWPFDocument document = new XWPFDocument()) {
            document.createParagraph().createRun().setText("一、填空题");
            document.createParagraph().createRun().setText("1. 答案是 ______。");
            document.createParagraph().createRun().setText("答案：甲");
            document.createParagraph().createRun().setText("二、知识点");
            document.createParagraph().createRun().setText("Spring IoC 概念");
            document.createParagraph().createRun().setText("1. 容器负责对象创建。");

            ParseResult result = parse(document);
            assertEquals(1, result.questions().size());
            assertEquals("甲", result.questions().get(0).getRawAnswer());
            assertEquals(1, result.skipCount());
        }
    }

    @Test
    void filtersChoiceAndShortAnswerBlocksBySectionTitles() throws Exception {
        ParseResult result = parse("填空03-合规-混排章节.docx");

        assertEquals(2, result.questions().size());
        assertEquals(2, result.skipCount());
        assertEquals(Arrays.asList("7", "北京"),
                result.questions().stream().map(QuestionCandidateDTO::getRawAnswer).toList());
        assertEquals("一周有 ______ 天。", result.questions().get(0).getStem());
        assertEquals("中国的首都是 ______。", result.questions().get(1).getStem());
    }

    @Test
    void filtersChoiceBlockWithoutSectionTitleByContent() throws Exception {
        ParseResult result = parse("填空04-合规-无标题混排.docx");

        assertEquals(1, result.questions().size());
        assertEquals(1, result.skipCount());
        assertEquals("7", result.questions().get(0).getRawAnswer());
        assertEquals("一周有 ______ 天。", result.questions().get(0).getStem());
    }

    @Test
    void readsAutoNumberedAndTextBoxQuestions() throws Exception {
        ParseResult result = parse("填空05-合规-自动编号与文本框.docx");
        List<QuestionCandidateDTO> questions = result.questions();

        assertEquals(2, questions.size());
        assertEquals(Arrays.asList("Object", "80"),
                questions.stream().map(QuestionCandidateDTO::getRawAnswer).toList());
        assertEquals("Java 中所有类的父类是 ______。", questions.get(0).getStem());
        assertEquals("HTTP 默认端口是 ______。", questions.get(1).getStem());
    }

    @Test
    void countBlanksOnlyCountsUnderscoresNotParentheses() {
        assertEquals(2, FillAnswerUtil.countBlanks("一周有 ______ 天，一年有 ______ 个月。"));
        assertEquals(0, FillAnswerUtil.countBlanks("括号（ ）和（甲）都不算空位。"));
    }

    static Stream<Arguments> invalidFixtures() {
        return Stream.of(
                Arguments.of("填空06-违规-区域内无空位.docx", "没有找到空位"),
                Arguments.of("填空07-违规-答案段数过多.docx", "答案行有 2 段"),
                Arguments.of("填空08-违规-答案行多余.docx", "答案行多余"),
                Arguments.of("填空09-违规-答案超长.docx", "答案不能超过 256 个字符"),
                Arguments.of("填空10-违规-内联含竖线.docx", "不能含半角竖线"),
                Arguments.of("填空11-违规-答案行重复.docx", "答案行重复"),
                Arguments.of("填空12-违规-填空区域有选项.docx", "出现了选项标记")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidFixtures")
    void invalidFixturesFailWithA0413(String fileName, String expectedMessage) throws Exception {
        BaseException ex = assertThrows(BaseException.class, () -> parse(fileName));

        assertEquals("A0413", ex.getCode());
        assertTrue(ex.getMessage().contains("第 "), ex.getMessage());
        assertTrue(ex.getMessage().contains(expectedMessage), ex.getMessage());
    }
}
