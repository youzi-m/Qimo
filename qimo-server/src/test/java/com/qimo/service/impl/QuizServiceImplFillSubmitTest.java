package com.qimo.service.impl;

import com.qimo.common.constant.QuestionTypeConstant;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.AnswerRecordMapper;
import com.qimo.mapper.LibraryMapper;
import com.qimo.mapper.QuestionMapper;
import com.qimo.mapper.QuizSessionMapper;
import com.qimo.mapper.SessionQuestionMapper;
import com.qimo.mapper.WrongQuestionMapper;
import com.qimo.pojo.dto.SubmitAnswerDTO;
import com.qimo.pojo.entity.AnswerRecord;
import com.qimo.pojo.entity.Question;
import com.qimo.pojo.entity.QuizSession;
import com.qimo.pojo.entity.SessionQuestion;
import com.qimo.pojo.entity.WrongQuestion;
import com.qimo.pojo.enums.SessionStatusEnum;
import com.qimo.pojo.vo.AnswerResultVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 填空题提交作答的判分分支。 */
class QuizServiceImplFillSubmitTest {

    private static final Long USER_ID = 7L;
    private static final Long SESSION_ID = 10L;
    private static final Long LIBRARY_ID = 20L;
    private static final Long QUESTION_ID = 100L;

    private QuizSessionMapper quizSessionMapper;
    private SessionQuestionMapper sessionQuestionMapper;
    private AnswerRecordMapper answerRecordMapper;
    private QuestionMapper questionMapper;
    private LibraryMapper libraryMapper;
    private WrongQuestionMapper wrongQuestionMapper;
    private QuizServiceImpl service;
    private Question question;

    @BeforeEach
    void setUp() {
        quizSessionMapper = mock(QuizSessionMapper.class);
        sessionQuestionMapper = mock(SessionQuestionMapper.class);
        answerRecordMapper = mock(AnswerRecordMapper.class);
        questionMapper = mock(QuestionMapper.class);
        libraryMapper = mock(LibraryMapper.class);
        wrongQuestionMapper = mock(WrongQuestionMapper.class);

        service = new QuizServiceImpl();
        ReflectionTestUtils.setField(service, "quizSessionMapper", quizSessionMapper);
        ReflectionTestUtils.setField(service, "sessionQuestionMapper", sessionQuestionMapper);
        ReflectionTestUtils.setField(service, "answerRecordMapper", answerRecordMapper);
        ReflectionTestUtils.setField(service, "questionMapper", questionMapper);
        ReflectionTestUtils.setField(service, "libraryMapper", libraryMapper);
        ReflectionTestUtils.setField(service, "wrongQuestionMapper", wrongQuestionMapper);

        UserContext.set(USER_ID, "WEB", "jti-1");

        when(quizSessionMapper.selectById(SESSION_ID)).thenReturn(QuizSession.builder()
                .id(SESSION_ID).userId(USER_ID).libraryId(LIBRARY_ID)
                .status(SessionStatusEnum.ONGOING.getCode()).total(1).build());
        when(sessionQuestionMapper.selectBySessionAndQuestion(SESSION_ID, QUESTION_ID))
                .thenReturn(SessionQuestion.builder()
                        .sessionId(SESSION_ID).questionId(QUESTION_ID).position(1).build());
        question = Question.builder()
                .id(QUESTION_ID).libraryId(LIBRARY_ID).seq(1)
                .type(QuestionTypeConstant.FILL)
                .stem("一周有（ ）天，一年有（ ）个月。")
                .options("[]").answer("7|12")
                .build();
        when(questionMapper.selectById(QUESTION_ID)).thenReturn(question);
        when(answerRecordMapper.selectBySessionAndQuestion(SESSION_ID, QUESTION_ID)).thenReturn(null);
        when(answerRecordMapper.insert(any(AnswerRecord.class))).thenReturn(1);
    }

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    private SubmitAnswerDTO dto(String userAnswer) {
        SubmitAnswerDTO dto = new SubmitAnswerDTO();
        dto.setQuestionId(QUESTION_ID);
        dto.setUserAnswer(userAnswer);
        return dto;
    }

    @Test
    void correctFillAnswerIsNormalizedAndSaved() {
        AnswerResultVO result = service.submitAnswer(SESSION_ID, dto(" 7 | 12 "));

        assertTrue(result.getJudgeable());
        assertTrue(result.getCorrect());
        assertEquals("7|12", result.getUserAnswer());
        assertEquals("7|12", result.getStandardAnswer());

        ArgumentCaptor<AnswerRecord> captor = ArgumentCaptor.forClass(AnswerRecord.class);
        verify(answerRecordMapper).insert(captor.capture());
        assertEquals("7|12", captor.getValue().getUserAnswer());
        assertEquals(Boolean.TRUE, captor.getValue().getCorrect());
        verify(wrongQuestionMapper).deleteByUserAndQuestion(USER_ID, QUESTION_ID);
        verify(wrongQuestionMapper, never()).upsert(any());
    }

    @Test
    void wrongFillAnswerIsRecordedAsWrongQuestion() {
        AnswerResultVO result = service.submitAnswer(SESSION_ID, dto("7|11"));

        assertFalse(result.getCorrect());
        assertEquals("7|12", result.getStandardAnswer());

        ArgumentCaptor<WrongQuestion> captor = ArgumentCaptor.forClass(WrongQuestion.class);
        verify(wrongQuestionMapper).upsert(captor.capture());
        assertEquals("7|11", captor.getValue().getLastAnswer());
        verify(wrongQuestionMapper, never()).deleteByUserAndQuestion(any(), any());
    }

    @Test
    void partialStandardAnswerIgnoresPendingBlank() {
        question.setAnswer("12|");   // 第 2 空待补

        AnswerResultVO result = service.submitAnswer(SESSION_ID, dto("12|随便写"));

        assertTrue(result.getJudgeable());
        assertTrue(result.getCorrect());
        assertEquals("12|", result.getStandardAnswer());
    }

    @Test
    void wrongBlankCountOrBlankPartThrowsA0404AndDoesNotInsert() {
        BaseException missing = assertThrows(BaseException.class,
                () -> service.submitAnswer(SESSION_ID, dto("7")));
        assertEquals("A0404", missing.getCode());

        BaseException emptyPart = assertThrows(BaseException.class,
                () -> service.submitAnswer(SESSION_ID, dto("7| ")));
        assertEquals("A0404", emptyPart.getCode());

        verify(answerRecordMapper, never()).insert(any());
    }

    @Test
    void fullyPendingQuestionIsNotJudged() {
        question.setAnswer(null);

        AnswerResultVO result = service.submitAnswer(SESSION_ID, dto("7|12"));

        assertFalse(result.getJudgeable());
        assertNull(result.getCorrect());
        assertNull(result.getStandardAnswer());

        ArgumentCaptor<AnswerRecord> captor = ArgumentCaptor.forClass(AnswerRecord.class);
        verify(answerRecordMapper).insert(captor.capture());
        assertNull(captor.getValue().getCorrect());
        verify(wrongQuestionMapper, never()).upsert(any());
        verify(wrongQuestionMapper, never()).deleteByUserAndQuestion(any(), any());
    }

    @Test
    void repeatSubmissionReturnsFirstResultWithoutInsertingAgain() {
        LocalDateTime now = LocalDateTime.now();
        when(answerRecordMapper.selectBySessionAndQuestion(SESSION_ID, QUESTION_ID))
                .thenReturn(AnswerRecord.builder()
                        .id(1L).sessionId(SESSION_ID).userId(USER_ID).libraryId(LIBRARY_ID)
                        .questionId(QUESTION_ID).userAnswer("7|11").correct(false)
                        .createTime(now).updateTime(now).build());

        AnswerResultVO result = service.submitAnswer(SESSION_ID, dto("7|12"));

        assertFalse(result.getCorrect());
        assertEquals("7|11", result.getUserAnswer());
        verify(answerRecordMapper, never()).insert(any());
        verify(wrongQuestionMapper, never()).upsert(any());
    }
}
