package com.qimo.parser;

import com.qimo.common.exception.BaseException;
import com.qimo.pojo.dto.QuestionCandidateDTO;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChooseParserTest {

    private final ChooseParser parser = new ChooseParser();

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

    static Stream<Arguments> validFixtures() {
        return Stream.of(
                Arguments.of("01-合规-单行选项.docx", 2),
                Arguments.of("02-合规-两栏选项.docx", 2),
                Arguments.of("03-合规-四栏选项.docx", 2),
                Arguments.of("04-合规-题干跨段.docx", 2),
                Arguments.of("05-合规-无答案.docx", 2),
                Arguments.of("06-合规-两个选项.docx", 2),
                Arguments.of("07-混排-选择填空简答.docx", 3),
                Arguments.of("08-违规-题号跳号.docx", 2),
                Arguments.of("10-违规-选项续行.docx", 1),
                Arguments.of("12-违规-表格排版.docx", 1),
                Arguments.of("13-合规-自动编号.docx", 2),
                Arguments.of("14-混排-填空区含表格.docx", 1),
                Arguments.of("15-合规-文本框题干.docx", 2),
                Arguments.of("16-合规-题干含图片.docx", 2),
                Arguments.of("19-合规-全角冒号选项.docx", 1),
                Arguments.of("20-合规-五个选项.docx", 1),
                Arguments.of("23-合规-颜色下划线选项答案.docx", 5)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validFixtures")
    void validFixturesParseWithExpectedQuestionCount(String fileName, int expectedCount)
            throws Exception {
        ParseResult result = parse(fileName);

        assertEquals(expectedCount, result.questions().size());
    }

    static Stream<Arguments> invalidFixtures() {
        return Stream.of(
                Arguments.of("09-违规-选项不连续.docx", "选项应为「C」，实际是「D」"),
                Arguments.of("11-违规-答案超范围.docx", "答案字母超出本题选项范围"),
                Arguments.of("17-违规-选项无题号.docx", "选项前面找不到题号"),
                Arguments.of("18-违规-选择题区无选项.docx", "没有找到选项"),
                Arguments.of("21-违规-选项区含答案正文.docx", "选项区出现了答案或解析内容"),
                Arguments.of("22-违规-超过六个选项.docx", "选择题最多六个选项")
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidFixtures")
    void invalidFixturesFailWithA0413(String fileName, String expectedMessage)
            throws Exception {
        BaseException ex = assertThrows(BaseException.class, () -> parse(fileName));

        assertEquals("A0413", ex.getCode());
        assertTrue(ex.getMessage().contains("第 "), ex.getMessage());
        assertTrue(ex.getMessage().contains(expectedMessage), ex.getMessage());
    }

    @Test
    void extractsAnswersAndOptionsFromSingleLineFixture() throws Exception {
        List<QuestionCandidateDTO> questions = parse("01-合规-单行选项.docx").questions();

        assertEquals("B", questions.get(0).getRawAnswer());
        assertEquals("D", questions.get(1).getRawAnswer());
        assertEquals(4, questions.get(0).getOptions().size());
        assertEquals(4, questions.get(1).getOptions().size());
        assertFalse(questions.get(0).getStem().contains("答案"));
        assertFalse(questions.get(1).getStem().contains("答案"));
    }

    @Test
    void handlesInlineAnswersAndStemsAcrossLines() throws Exception {
        List<QuestionCandidateDTO> questions = parse("02-合规-两栏选项.docx").questions();
        assertEquals("AC", questions.get(0).getRawAnswer());
        assertEquals("ABD", questions.get(1).getRawAnswer());
        assertEquals(4, questions.get(0).getOptions().size());
        // 括号答案在题干末尾时整体删掉，不再保留占位
        assertFalse(questions.get(0).getStem().contains("AC"));

        List<QuestionCandidateDTO> crossLine = parse("04-合规-题干跨段.docx").questions();
        assertEquals("单级文件目录不能解决______的问题，"
                        + "多用户系统所用的文件目录结构至少应是二级目录。",
                crossLine.get(0).getStem());
    }

    @Test
    void stripsOptionFillerAndKeepsFiveOptions() throws Exception {
        List<QuestionCandidateDTO> fourColumn = parse("03-合规-四栏选项.docx").questions();
        assertFalse(fourColumn.get(0).getOptions().get(0).getText().endsWith("···"));

        List<QuestionCandidateDTO> fiveOptions = parse("20-合规-五个选项.docx").questions();
        assertEquals(5, fiveOptions.get(0).getOptions().size());
        assertEquals("ACE", fiveOptions.get(0).getRawAnswer());
    }

    @Test
    void missingAnswersStayNull() throws Exception {
        List<QuestionCandidateDTO> questions = parse("05-合规-无答案.docx").questions();

        assertNull(questions.get(0).getRawAnswer());
        assertNull(questions.get(1).getRawAnswer());
    }

    @Test
    void recognizesKnowledgePointHeadingWithoutFollowingQuestionNumber() throws Exception {
        try (XWPFDocument document = new XWPFDocument()) {
            document.createParagraph().createRun().setText("一、选择题");
            document.createParagraph().createRun().setText("1. 第一题");
            document.createParagraph().createRun().setText("A. 甲");
            document.createParagraph().createRun().setText("B. 乙");
            document.createParagraph().createRun().setText("答案：A");
            document.createParagraph().createRun().setText("二、知识点");
            document.createParagraph().createRun().setText("Spring IoC 概念");
            document.createParagraph().createRun().setText("1. 容器负责对象创建。");

            ParseResult result = parse(document);
            assertEquals(1, result.questions().size());
            assertEquals("A", result.questions().get(0).getRawAnswer());
            assertEquals(1, result.skipCount());
        }
    }

    @Test
    void handlesAutoNumberingTextBoxesGapsContinuationAndTables() throws Exception {
        assertEquals(2, parse("13-合规-自动编号.docx").questions().size());
        assertEquals("这道题的题干写在文本框里",
                parse("15-合规-文本框题干.docx").questions().get(0).getStem());

        List<QuestionCandidateDTO> gaps = parse("08-违规-题号跳号.docx").questions();
        assertEquals(2, gaps.get(0).getOptions().size());
        assertEquals(4, gaps.get(1).getOptions().size());

        assertEquals(2, parse("10-违规-选项续行.docx").questions().get(0).getOptions().size());
        assertEquals(4, parse("12-违规-表格排版.docx").questions().get(0).getOptions().size());

        List<QuestionCandidateDTO> fullWidth = parse("19-合规-全角冒号选项.docx").questions();
        assertEquals(4, fullWidth.get(0).getOptions().size());
        assertEquals("C", fullWidth.get(0).getRawAnswer());
    }

    @Test
    void infersAnswersFromRedOptionsOnly() throws Exception {
        List<QuestionCandidateDTO> questions = parse("23-合规-颜色下划线选项答案.docx").questions();

        assertEquals(5, questions.size());
        assertEquals("B", questions.get(0).getRawAnswer());
        assertEquals("A", questions.get(1).getRawAnswer());
        assertEquals("D", questions.get(2).getRawAnswer());
        assertEquals("AC", questions.get(3).getRawAnswer());
        // 只有 Word 下划线、没有红色：不再作为答案
        assertNull(questions.get(4).getRawAnswer());
        assertEquals(4, questions.get(0).getOptions().size());
        assertEquals("jsp →", questions.get(0).getOptions().get(1).getText());
    }

    @Test
    void mixedFixturesFilterOutNonChoiceBlocks() throws Exception {
        ParseResult mixed = parse("07-混排-选择填空简答.docx");
        assertEquals(3, mixed.questions().size());
        assertTrue(mixed.skipCount() > 0);
        assertFalse(mixed.questions().stream()
                .flatMap(q -> q.getOptions().stream())
                .anyMatch(o -> o.getText() != null && o.getText().contains("填空题")));

        ParseResult tableInFill = parse("14-混排-填空区含表格.docx");
        assertEquals(1, tableInFill.questions().size());
    }
}
