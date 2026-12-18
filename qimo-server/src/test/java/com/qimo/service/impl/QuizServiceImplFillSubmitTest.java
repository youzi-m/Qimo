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
import com.qimo.pojo.entity.Library;
import com.qimo.pojo.entity.Question;
import com.qimo.pojo.entity.QuizSession;
import com.qimo.pojo.entity.SessionQuestion;
import com.qimo.pojo.entity.WrongQuestion;
import com.qimo.pojo.enums.OrderModeEnum;
import com.qimo.pojo.enums.SessionStatusEnum;
import com.qimo.pojo.vo.AnswerResultVO;
import com.qimo.pojo.vo.QuizItemVO;
import com.qimo.pojo.vo.QuizItemsVO;
import com.qimo.pojo.vo.QuizQuestionPageVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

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
                .status(SessionStatusEnum.ONGOING.getCode())
                .orderMode(OrderModeEnum.SEQUENTIAL.getCode()).total(1).build());
        when(sessionQuestionMapper.selectBySessionAndQuestion(SESSION_ID, QUESTION_ID))
                .thenReturn(SessionQuestion.builder()
                        .sessionId(SESSION_ID).questionId(QUESTION_ID).position(1).build());
        when(sessionQuestionMapper.selectBySessionAndPosition(SESSION_ID, 1))
                .thenReturn(SessionQuestion.builder()
                        .sessionId(SESSION_ID).questionId(QUESTION_ID).position(1).build());
        when(libraryMapper.selectById(LIBRARY_ID)).thenReturn(Library.builder()
                .id(LIBRARY_ID).userId(USER_ID).title("常识")
                .questionType(QuestionTypeConstant.FILL).build());
        question = Question.builder()
                .id(QUESTION_ID).libraryId(LIBRARY_ID).seq(1)
                .type(QuestionTypeConstant.FILL)
                .stem("一周有（ ）天，一年有（ ）个月。")
                .options("[]").answer("7|12")
                .build();
        when(questionMapper.selectById(QUESTION_ID)).thenReturn(question);
        when(answerRecordMapper.selectBySessionAndQuestion(SESSION_ID, QUESTION_ID)).thenReturn(null);
        when(answerRecordMapper.insert(any(AnswerRecord.class))).thenReturn(1);
        when(answerRecordMapper.selectBySession(SESSION_ID)).thenReturn(List.of());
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
    void partialStandardAnswerMakesWholeQuestionPending() {
        question.setAnswer("12|");   // 第 2 空待补：整题不参与判分

        AnswerResultVO result = service.submitAnswer(SESSION_ID, dto("12|随便写"));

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
    void wrongBlankCountOrBlankPartThrowsA0404AndDoesNotInsert() {
        BaseException missing = assertThrows(BaseException.class,
                () -> service.submitAnswer(SESSION_ID, dto("7")));
        assertEquals("A0404", missing.getCode());
        assertEquals("本题有 2 个空，提交的答案是 1 段", missing.getMessage());

        BaseException emptyPart = assertThrows(BaseException.class,
                () -> service.submitAnswer(SESSION_ID, dto("7| ")));
        assertEquals("A0404", emptyPart.getCode());
        assertEquals("第 2 空还没有填写", emptyPart.getMessage());

        verify(answerRecordMapper, never()).insert(any());
    }

    @Test
    void fullWidthInputIsJudgedCorrectButStoredAsTyped() {
        AnswerResultVO result = service.submitAnswer(SESSION_ID, dto("７|１２"));

        assertTrue(result.getCorrect());
        assertEquals("７|１２", result.getUserAnswer());
        ArgumentCaptor<AnswerRecord> captor = ArgumentCaptor.forClass(AnswerRecord.class);
        verify(answerRecordMapper).insert(captor.capture());
        assertEquals("７|１２", captor.getValue().getUserAnswer());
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

    @Test
    void questionResponseCarriesTypeAndFillWithCommaStaysNotMultiple() {
        question.setAnswer("北京,上海|4");
        when(questionMapper.selectBySessionPosition(SESSION_ID, 1)).thenReturn(question);

        QuizQuestionPageVO page = service.getQuestionAt(SESSION_ID, 1);

        assertEquals(QuestionTypeConstant.FILL, page.getQuestion().getType());
        assertFalse(page.getQuestion().getMultiple());
        assertTrue(page.getQuestion().getOptions().isEmpty());
        assertNull(page.getQuestion().getMyAnswer());
    }

    @Test
    void answeredPartialStandardQuestionHidesJudgeFields() {
        question.setAnswer("12|");
        AnswerRecord oldRecord = AnswerRecord.builder()
                .id(1L).sessionId(SESSION_ID).userId(USER_ID).libraryId(LIBRARY_ID)
                .questionId(QUESTION_ID).userAnswer("12|4").correct(true).build();
        when(answerRecordMapper.selectBySessionAndQuestion(SESSION_ID, QUESTION_ID))
                .thenReturn(oldRecord);
        when(questionMapper.selectBySessionPosition(SESSION_ID, 1)).thenReturn(question);

        QuizQuestionPageVO page = service.getQuestionAt(SESSION_ID, 1);

        assertFalse(page.getQuestion().getJudgeable());
        assertNull(page.getQuestion().getCorrect());
        assertNull(page.getQuestion().getStandardAnswer());
        assertEquals("12|4", page.getQuestion().getMyAnswer());
    }

    @Test
    void choiceQuestionResponseStaysMultiple() {
        question.setType(QuestionTypeConstant.CHOICE);
        question.setAnswer("A,C");
        when(questionMapper.selectBySessionPosition(SESSION_ID, 1)).thenReturn(question);

        QuizQuestionPageVO page = service.getQuestionAt(SESSION_ID, 1);

        assertEquals(QuestionTypeConstant.CHOICE, page.getQuestion().getType());
        assertTrue(page.getQuestion().getMultiple());
    }

    @Test
    void itemPanelDerivesMultipleFromType() {
        when(questionMapper.selectPositionWithQuestion(SESSION_ID)).thenReturn(List.of(
                Map.of("position", 1, "questionId", 101L, "answer", "北京,上海",
                        "type", QuestionTypeConstant.FILL),
                Map.of("position", 2, "questionId", 102L, "answer", "A,C",
                        "type", QuestionTypeConstant.CHOICE)));

        QuizItemsVO items = service.getSessionItems(SESSION_ID);

        assertEquals(2, items.getItems().size());
        QuizItemVO fillItem = items.getItems().get(0);
        QuizItemVO choiceItem = items.getItems().get(1);
        assertEquals(1, fillItem.getPosition());
        assertFalse(fillItem.getMultiple());
        assertTrue(choiceItem.getMultiple());
    }
}
