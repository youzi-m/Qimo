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
    void judgeIsCaseSensitiveAndKeepsInnerSpaces() {
        assertTrue(FillAnswerUtil.judge("北京|上海", "北京|上海"));
        assertTrue(FillAnswerUtil.judge(" 北京 | 上海 ", "北京|上海"));
        assertFalse(FillAnswerUtil.judge("not found", "Not Found"));
        assertFalse(FillAnswerUtil.judge("a  b", "a b"));
    }

    @Test
    void judgeTreatsFullWidthAsciiAsHalfWidth() {
        // 手机输入法打出的全角字母、数字、括号、标点与半角判为相同
        assertTrue(FillAnswerUtil.judge("Ａ", "A"));
        assertTrue(FillAnswerUtil.judge("skew（）", "skew()"));
        assertTrue(FillAnswerUtil.judge("ｈ２ｏ|１２", "h2o|12"));
        assertTrue(FillAnswerUtil.judge("a,b", "a，b"));
        assertTrue(FillAnswerUtil.judge("a　b", "a b"));
        // 大小写仍区分；中文句号、顿号不在全角 ASCII 区，不归一
        assertFalse(FillAnswerUtil.judge("ａ", "A"));
        assertFalse(FillAnswerUtil.judge("北京。", "北京."));
        assertFalse(FillAnswerUtil.judge("甲、乙", "甲,乙"));
    }

    @Test
    void toHalfWidthOnlyMapsFullWidthAsciiAndIdeographicSpace() {
        assertEquals("ABC123(),;:!?", FillAnswerUtil.toHalfWidth("ＡＢＣ１２３（），；：！？"));
        assertEquals("a b", FillAnswerUtil.toHalfWidth("a　b"));
        assertEquals("北京。、", FillAnswerUtil.toHalfWidth("北京。、"));
        assertNull(FillAnswerUtil.toHalfWidth(null));
    }

    @Test
    void errorMessagesExplainWhyAnswerIsInvalid() {
        assertEquals("本题有 2 个空，提交的答案是 1 段", FillAnswerUtil.userAnswerError("北京", 2));
        assertEquals("第 2 空还没有填写", FillAnswerUtil.userAnswerError("北京| ", 2));
        assertEquals("答案不能为空", FillAnswerUtil.userAnswerError(" ", 1));
        assertEquals("答案总长不能超过 256 个字符",
                FillAnswerUtil.userAnswerError("a".repeat(257), 1));
        assertNull(FillAnswerUtil.userAnswerError("北京|上海", 2));

        assertEquals("本题只有 2 个空，答案却有 3 段", FillAnswerUtil.standardAnswerError("1|2|3", 2));
        assertEquals("至少要填写一个空的答案", FillAnswerUtil.standardAnswerError(";", 2));
        assertEquals("答案总长不能超过 256 个字符",
                FillAnswerUtil.standardAnswerError("a".repeat(255) + "|b", 2));
        assertNull(FillAnswerUtil.standardAnswerError("12", 2));
    }

    @Test
    void judgeRequiresCompleteStandardAnswer() {
        // 任一空没有标准答案 → 整题待补，judge 一律 false
        assertFalse(FillAnswerUtil.judge("12|随便写什么", "12|"));
        assertFalse(FillAnswerUtil.judge("12|4", "12|"));
        assertFalse(FillAnswerUtil.judge("随便|上海", "|上海"));
        assertFalse(FillAnswerUtil.judge("甲|乙", "|"));
        assertFalse(FillAnswerUtil.judge("甲|乙", "甲||乙"));
    }

    @Test
    void completeStandardAnswerRequiresNoEmptySegment() {
        assertTrue(FillAnswerUtil.isComplete("北京|上海"));
        assertTrue(FillAnswerUtil.isComplete("北京"));
        assertFalse(FillAnswerUtil.isComplete(null));
        assertFalse(FillAnswerUtil.isComplete(""));
        assertFalse(FillAnswerUtil.isComplete("12|"));
        assertFalse(FillAnswerUtil.isComplete("|上海"));
        assertFalse(FillAnswerUtil.isComplete("甲||乙"));
        assertFalse(FillAnswerUtil.isComplete("|"));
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
        assertEquals("甲||乙", FillAnswerUtil.normalizeStandardAnswer("甲||乙", 3));
        assertEquals("北京", FillAnswerUtil.normalizeStandardAnswer(" 北京 ", 1));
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
