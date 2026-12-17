package com.qimo.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChooseAnswerUtilTest {

    @Test
    void normalizeTrimsUppercasesSortsAndDeduplicates() {
        assertEquals("A,C", ChooseAnswerUtil.normalize(" a，c "));
        assertEquals("A,C", ChooseAnswerUtil.normalize("c,a,a"));
        assertEquals("A,B", ChooseAnswerUtil.normalize("B A"));
        assertEquals("A,C", ChooseAnswerUtil.normalize("A、C"));
    }

    @Test
    void normalizeReturnsNullForBlankOrNoLetters() {
        assertNull(ChooseAnswerUtil.normalize(null));
        assertNull(ChooseAnswerUtil.normalize("   "));
        assertNull(ChooseAnswerUtil.normalize("123"));
    }

    @Test
    void isLegalAcceptsLettersAndAllowedSeparators() {
        assertTrue(ChooseAnswerUtil.isLegal("A"));
        assertTrue(ChooseAnswerUtil.isLegal("a,c"));
        assertTrue(ChooseAnswerUtil.isLegal("A，C"));
        assertTrue(ChooseAnswerUtil.isLegal("A、C"));
        assertTrue(ChooseAnswerUtil.isLegal("A C"));
    }

    @Test
    void isLegalRejectsNullAndOtherCharacters() {
        assertFalse(ChooseAnswerUtil.isLegal(null));
        assertFalse(ChooseAnswerUtil.isLegal("A,C；"));
        assertFalse(ChooseAnswerUtil.isLegal("A1"));
        assertFalse(ChooseAnswerUtil.isLegal("答案A"));
    }

    @Test
    void judgeComparesNormalizedAnswers() {
        assertTrue(ChooseAnswerUtil.judge("a,c", "A,C"));
        assertTrue(ChooseAnswerUtil.judge("C,A", "A,C"));
        assertTrue(ChooseAnswerUtil.judge("A、C", "A,C"));
        assertTrue(ChooseAnswerUtil.judge("B", "B"));
    }

    @Test
    void judgeRejectsIncompleteWrongOrEmptyAnswers() {
        assertFalse(ChooseAnswerUtil.judge("A", "A,C"));
        assertFalse(ChooseAnswerUtil.judge("A,B", "A,C"));
        assertFalse(ChooseAnswerUtil.judge("A,C", "A"));
        assertFalse(ChooseAnswerUtil.judge("", "A"));
        assertFalse(ChooseAnswerUtil.judge(null, "A"));
    }
}
