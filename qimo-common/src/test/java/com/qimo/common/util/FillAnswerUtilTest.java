package com.qimo.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FillAnswerUtilTest {

    @Test
    void countsUnderscoreAndEmptyParenthesisBlanks() {
        assertEquals(2, FillAnswerUtil.countBlanks("一周有 ______ 天，一年有（ ）个月。"));
        assertEquals(1, FillAnswerUtil.countBlanks("中国的首都是（ ）。"));
        assertEquals(1, FillAnswerUtil.countBlanks("中国的首都是（______）。"));
        assertEquals(2, FillAnswerUtil.countBlanks("请填写（ ）和 ( ) 。"));
        assertEquals(0, FillAnswerUtil.countBlanks("没有空位。"));
        assertEquals(0, FillAnswerUtil.countBlanks("一周有（10分）天。"));
        assertEquals(0, FillAnswerUtil.countBlanks(null));
    }

    @Test
    void normalizeUserAnswerTrimsEachBlank() {
        assertEquals("北京|上海", FillAnswerUtil.normalizeUserAnswer(" 北京 | 上海 ", 2));
        assertEquals("北京", FillAnswerUtil.normalizeUserAnswer("  北京  ", 1));
        assertEquals("7|12", FillAnswerUtil.normalizeUserAnswer("7|12", 2));
    }

    @Test
    void normalizeUserAnswerRejectsWrongCountEmptyPartOrTooLong() {
        assertNull(FillAnswerUtil.normalizeUserAnswer("北京", 2));
        assertNull(FillAnswerUtil.normalizeUserAnswer("北京|", 1));
        assertNull(FillAnswerUtil.normalizeUserAnswer("北京||上海", 3));
        assertNull(FillAnswerUtil.normalizeUserAnswer("北京|上海", 1));
        assertNull(FillAnswerUtil.normalizeUserAnswer(" ", 1));
        assertNull(FillAnswerUtil.normalizeUserAnswer(null, 1));
        assertNull(FillAnswerUtil.normalizeUserAnswer("北京", 0));

        String max = "a".repeat(FillAnswerUtil.MAX_ANSWER_LENGTH);
        assertEquals(max, FillAnswerUtil.normalizeUserAnswer(max, 1));
        assertNull(FillAnswerUtil.normalizeUserAnswer(max + "a", 1));
    }

    @Test
    void judgeIsCaseAndWidthSensitiveAndKeepsInnerSpaces() {
        assertTrue(FillAnswerUtil.judge("北京|上海", "北京|上海"));
        assertTrue(FillAnswerUtil.judge(" 北京 | 上海 ", "北京|上海"));
        assertFalse(FillAnswerUtil.judge("not found", "Not Found"));
        assertFalse(FillAnswerUtil.judge("Ａ", "A"));
        assertFalse(FillAnswerUtil.judge("a  b", "a b"));
    }

    @Test
    void judgeComparesOnlyBlanksWithStandardAnswer() {
        // 标准答案 12|：第 2 空待补，不参与比较
        assertTrue(FillAnswerUtil.judge("12|随便写什么", "12|"));
        assertFalse(FillAnswerUtil.judge("13|随便写什么", "12|"));
        // 第 1 空待补，只比第 2 空
        assertTrue(FillAnswerUtil.judge("随便|上海", "|上海"));
        assertFalse(FillAnswerUtil.judge("随便|北京", "|上海"));
        // 没有任何标准答案：调用方应判为待补题，judge 返回 false
        assertFalse(FillAnswerUtil.judge("甲|乙", "|"));
    }

    @Test
    void judgeRejectsNullOrDifferentSegmentCount() {
        assertFalse(FillAnswerUtil.judge(null, "北京|上海"));
        assertFalse(FillAnswerUtil.judge("北京|上海", null));
        assertFalse(FillAnswerUtil.judge("北京", "北京|上海"));
        assertFalse(FillAnswerUtil.judge("北京|上海", "北京"));
    }

    @Test
    void normalizeStandardAnswerAllowsMissingAndEmptySegments() {
        assertEquals("12|", FillAnswerUtil.normalizeStandardAnswer("12", 2));
        assertEquals("12|", FillAnswerUtil.normalizeStandardAnswer("12|", 2));
        assertEquals("|上海", FillAnswerUtil.normalizeStandardAnswer(";上海", 2));
        assertEquals("甲|乙", FillAnswerUtil.normalizeStandardAnswer("甲;乙", 2));
        assertEquals("甲|乙", FillAnswerUtil.normalizeStandardAnswer("甲|乙", 2));
        assertEquals("甲|乙", FillAnswerUtil.normalizeStandardAnswer("甲；乙", 2));
        assertEquals("甲|乙", FillAnswerUtil.normalizeStandardAnswer(" 甲 | 乙 ", 2));
    }

    @Test
    void normalizeStandardAnswerRejectsTooManyPartsAllEmptyOrTooLong() {
        assertNull(FillAnswerUtil.normalizeStandardAnswer("12|3|4", 2));
        assertNull(FillAnswerUtil.normalizeStandardAnswer("", 2));
        assertNull(FillAnswerUtil.normalizeStandardAnswer("   ", 2));
        assertNull(FillAnswerUtil.normalizeStandardAnswer(";;", 3));
        assertNull(FillAnswerUtil.normalizeStandardAnswer("12", 0));
        assertNull(FillAnswerUtil.normalizeStandardAnswer("a".repeat(255) + "|b", 2));
        assertEquals("a".repeat(254) + "|b",
                FillAnswerUtil.normalizeStandardAnswer("a".repeat(254) + "|b", 2));
    }
}
