package com.qimo.parser;

import com.qimo.common.exception.BaseException;
import com.qimo.pojo.dto.QuestionCandidateDTO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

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

    @Test
    void parsesBasicBlanksAnswersAndInlineAnswers() throws Exception {
        ParseResult result = parse("填空01-合规-基础空位与答案.docx");
        List<QuestionCandidateDTO> questions = result.questions();

        assertEquals(6, questions.size());
        assertEquals(0, result.skipCount());
        assertEquals(Arrays.asList("北京", "7|12", "山东|山西", "红|绿|蓝", "北京|上海", "北京|上海"),
                questions.stream().map(QuestionCandidateDTO::getRawAnswer).toList());

        // 答案行 + 解析行
        assertEquals("中华人民共和国首都是 ______。", questions.get(0).getStem());
        assertEquals("常识题。", questions.get(0).getAnalysis());

        // 全角分号、竖线、以及下划线多空答案
        assertEquals("一周有（ ）天，一年有（ ）个月。", questions.get(1).getStem());
        assertEquals("三原色是 ______、______、______。", questions.get(3).getStem());

        // 括号里的内联答案从题干抹掉，答案顺序和空位顺序一致
        assertEquals("中国的首都是（ ），最大的城市是（ ）。", questions.get(4).getStem());
        assertEquals("甲是（ ），乙是 ______。", questions.get(5).getStem());
        assertFalse(questions.get(4).getStem().contains("北京"));
        assertFalse(questions.get(4).getStem().contains("上海"));

        for (QuestionCandidateDTO question : questions) {
            assertTrue(question.getOptions().isEmpty());
        }
    }

    @Test
    void parsesSkewAnswerFillerDotsPartialAnswersScoresAndCase() throws Exception {
        ParseResult result = parse("填空02-合规-特殊空位与待补.docx");
        List<QuestionCandidateDTO> questions = result.questions();

        assertEquals(10, questions.size());
        assertEquals(Arrays.asList("skew()", "北京", "12|", "|上海", "H2O", "7", "12",
                        "Not Found", null, null),
                questions.stream().map(QuestionCandidateDTO::getRawAnswer).toList());

        // 括号里嵌套 skew() 且两边有填充点：只留 skew()，题干化为空括号
        assertEquals("能将元素进行扭曲的方法是 （ ）。", questions.get(0).getStem());

        // （______）算 1 个空位，内联体被换成（ ）
        assertEquals("中国的首都是（ ）。", questions.get(1).getStem());
        assertEquals("一年有（ ）个月，（ ）个季节。", questions.get(2).getStem());
        assertEquals("甲是（ ），乙是（ ）。", questions.get(3).getStem());

        // 分数标注不算空位，原样留在题干里
        assertEquals("请写出水的化学式：______。（2分）", questions.get(4).getStem());
        assertEquals("一周有（ ）天。（10分）", questions.get(5).getStem());
        assertEquals("一年有（ ）个月。（每空2分）", questions.get(6).getStem());

        // 区分大小写：大小写原样保存
        assertEquals("HTTP 状态码 404 的含义是 ______。", questions.get(7).getStem());
        assertNull(questions.get(8).getRawAnswer());
        assertNull(questions.get(9).getRawAnswer());

        for (QuestionCandidateDTO question : questions) {
            assertTrue(question.getOptions().isEmpty());
        }
    }

    @Test
    void parsesRedWordUnderlinedAndLiteralUnderscoreInlineAnswers() throws Exception {
        ParseResult result = parse("填空13-合规-颜色与下划线内联.docx");
        List<QuestionCandidateDTO> questions = result.questions();

        assertEquals(9, questions.size());
        assertEquals(Arrays.asList("阻塞", "阻塞", "阻塞", "阻塞", "甲|乙",
                        "和", "阻塞", "A|B", "甲|乙"),
                questions.stream().map(QuestionCandidateDTO::getRawAnswer).toList());
        assertEquals("在进程状态转换中，不可能直接从（ ）状态转换到执行状态。",
                questions.get(0).getStem());
        assertEquals("不可能直接从（ ）状态转换到执行状态。", questions.get(1).getStem());
        assertEquals("不可能直接从（ ）状态转换到执行状态。", questions.get(2).getStem());
        assertEquals("不可能直接从（ ）状态转换到执行状态。", questions.get(3).getStem());
        // 黑字连接词受旧版启发式保护：仍是两个空，由答案行补齐
        assertEquals("甲___和___乙。", questions.get(4).getStem());
        // 红字连接词是强信号：一个空、答案“和”
        assertEquals("连词（ ）表示并列。", questions.get(5).getStem());
        // Word 下划线 + 字面下划线同时出现，只算一个空
        assertEquals("不可能直接从（ ）状态转换到执行状态。", questions.get(6).getStem());
        // 旧版顿号拆多空
        assertEquals("请填写（ ）、（ ）。", questions.get(7).getStem());
        // 黑字中间含句读标点 → 不配对
        assertEquals("甲___。___乙。", questions.get(8).getStem());
    }

    @Test
    void filtersChoiceAndShortAnswerBlocksBySectionTitles() throws Exception {
        ParseResult result = parse("填空03-合规-混排章节.docx");

        assertEquals(2, result.questions().size());
        assertEquals(2, result.skipCount());
        assertEquals(Arrays.asList("7", "北京"),
                result.questions().stream().map(QuestionCandidateDTO::getRawAnswer).toList());
        assertEquals("一周有 ______ 天。", result.questions().get(0).getStem());
        assertEquals("中国的首都是（ ）。", result.questions().get(1).getStem());
    }

    @Test
    void filtersChoiceBlockWithoutSectionTitleByContent() throws Exception {
        ParseResult result = parse("填空04-合规-无标题混排.docx");

        assertEquals(1, result.questions().size());
        assertEquals(1, result.skipCount());
        assertEquals("7", result.questions().get(0).getRawAnswer());
        assertEquals("一周有（ ）天。", result.questions().get(0).getStem());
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
