package com.qimo.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnswerUtilTest {

    @Test
    void normalizeTrimsUppercasesSortsAndDeduplicates() {
        assertEquals("A,C", AnswerUtil.normalize(" a，c "));
        assertEquals("A,C", AnswerUtil.normalize("c,a,a"));
        assertEquals("A,B", AnswerUtil.normalize("B A"));
        assertEquals("A,C", AnswerUtil.normalize("A、C"));
    }

    @Test
    void normalizeReturnsNullForBlankOrNoLetters() {
        assertNull(AnswerUtil.normalize(null));
        assertNull(AnswerUtil.normalize("   "));
        assertNull(AnswerUtil.normalize("123"));
    }

    @Test
    void isLegalAcceptsLettersAndAllowedSeparators() {
        assertTrue(AnswerUtil.isLegal("A"));
        assertTrue(AnswerUtil.isLegal("a,c"));
        assertTrue(AnswerUtil.isLegal("A，C"));
        assertTrue(AnswerUtil.isLegal("A、C"));
        assertTrue(AnswerUtil.isLegal("A C"));
    }

    @Test
    void isLegalRejectsNullAndOtherCharacters() {
        assertFalse(AnswerUtil.isLegal(null));
        assertFalse(AnswerUtil.isLegal("A,C；"));
        assertFalse(AnswerUtil.isLegal("A1"));
        assertFalse(AnswerUtil.isLegal("答案A"));
    }

    @Test
    void judgeComparesNormalizedAnswers() {
        assertTrue(AnswerUtil.judge("a,c", "A,C"));
        assertTrue(AnswerUtil.judge("C,A", "A,C"));
        assertTrue(AnswerUtil.judge("A、C", "A,C"));
        assertTrue(AnswerUtil.judge("B", "B"));
    }

    @Test
    void judgeRejectsIncompleteWrongOrEmptyAnswers() {
        assertFalse(AnswerUtil.judge("A", "A,C"));
        assertFalse(AnswerUtil.judge("A,B", "A,C"));
        assertFalse(AnswerUtil.judge("A,C", "A"));
        assertFalse(AnswerUtil.judge("", "A"));
        assertFalse(AnswerUtil.judge(null, "A"));
    }
}
