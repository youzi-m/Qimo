package com.qimo.service.impl;

import com.qimo.common.constant.QuestionTypeConstant;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.AnswerRecordMapper;
import com.qimo.mapper.LibraryMapper;
import com.qimo.mapper.QuestionAnswerLogMapper;
import com.qimo.mapper.QuestionMapper;
import com.qimo.mapper.SessionQuestionMapper;
import com.qimo.mapper.WrongQuestionMapper;
import com.qimo.pojo.entity.AnswerRecord;
import com.qimo.pojo.entity.Library;
import com.qimo.pojo.entity.Question;
import com.qimo.pojo.entity.QuestionAnswerLog;
import com.qimo.pojo.entity.WrongQuestion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 修正答案的填空分支：归一化、全量重算、错题同步。 */
class QuestionServiceImplFixAnswerTest {

    private static final Long USER_ID = 7L;
    private static final Long LIBRARY_ID = 20L;
    private static final Long QUESTION_ID = 100L;

    private QuestionMapper questionMapper;
    private LibraryMapper libraryMapper;
    private AnswerRecordMapper answerRecordMapper;
    private WrongQuestionMapper wrongQuestionMapper;
    private QuestionAnswerLogMapper questionAnswerLogMapper;
    private SessionQuestionMapper sessionQuestionMapper;
    private QuestionServiceImpl service;
    private Question question;

    @BeforeEach
    void setUp() {
        questionMapper = mock(QuestionMapper.class);
        libraryMapper = mock(LibraryMapper.class);
        answerRecordMapper = mock(AnswerRecordMapper.class);
        wrongQuestionMapper = mock(WrongQuestionMapper.class);
        questionAnswerLogMapper = mock(QuestionAnswerLogMapper.class);
        sessionQuestionMapper = mock(SessionQuestionMapper.class);

        service = new QuestionServiceImpl();
        ReflectionTestUtils.setField(service, "questionMapper", questionMapper);
        ReflectionTestUtils.setField(service, "libraryMapper", libraryMapper);
        ReflectionTestUtils.setField(service, "answerRecordMapper", answerRecordMapper);
        ReflectionTestUtils.setField(service, "wrongQuestionMapper", wrongQuestionMapper);
        ReflectionTestUtils.setField(service, "questionAnswerLogMapper", questionAnswerLogMapper);
        ReflectionTestUtils.setField(service, "sessionQuestionMapper", sessionQuestionMapper);

        UserContext.set(USER_ID, "WEB", "jti-1");

        question = Question.builder()
                .id(QUESTION_ID).libraryId(LIBRARY_ID).seq(1)
                .type(QuestionTypeConstant.FILL)
                .stem("一年有（ ）个月，（ ）个季节。")
                .options("[]").answer("12|4")
                .build();
        when(questionMapper.selectById(QUESTION_ID)).thenReturn(question);
        when(libraryMapper.selectById(LIBRARY_ID)).thenReturn(Library.builder()
                .id(LIBRARY_ID).userId(USER_ID).title("常识")
                .questionType(QuestionTypeConstant.FILL).build());
        when(questionMapper.updateAnswer(eq(QUESTION_ID), anyString(), any(LocalDateTime.class)))
                .thenReturn(1);
        when(answerRecordMapper.selectByQuestionId(QUESTION_ID)).thenReturn(List.of());
    }

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @Test
    void fillFixCompleteAnswerRecomputesOnlyChangedRecords() {
        AnswerRecord flipsToWrong = AnswerRecord.builder()
                .id(1L).sessionId(30L).userId(USER_ID).libraryId(LIBRARY_ID).questionId(QUESTION_ID)
                .userAnswer("12|4").correct(true).build();
        AnswerRecord flipsToCorrect = AnswerRecord.builder()
                .id(2L).sessionId(30L).userId(USER_ID).libraryId(LIBRARY_ID).questionId(QUESTION_ID)
                .userAnswer("12|5").correct(false).build();
        AnswerRecord staysWrong = AnswerRecord.builder()
                .id(3L).sessionId(30L).userId(USER_ID).libraryId(LIBRARY_ID).questionId(QUESTION_ID)
                .userAnswer("11|4").correct(false).build();
        when(answerRecordMapper.selectByQuestionId(QUESTION_ID))
                .thenReturn(List.of(flipsToWrong, flipsToCorrect, staysWrong));

        service.fixAnswer(QUESTION_ID, "12;5");

        verify(questionMapper).updateAnswer(eq(QUESTION_ID), eq("12|5"), any(LocalDateTime.class));

        ArgumentCaptor<QuestionAnswerLog> log = ArgumentCaptor.forClass(QuestionAnswerLog.class);
        verify(questionAnswerLogMapper).insert(log.capture());
        assertEquals("12|4", log.getValue().getOldAnswer());
        assertEquals("12|5", log.getValue().getNewAnswer());
        assertEquals(USER_ID, log.getValue().getOperatorId());

        // 新答案 12|5：id1 由对翻错、id2 由错翻对，id3 仍错；只更新翻转的两条
        verify(answerRecordMapper).updateCorrect(eq(1L), eq(false), any(LocalDateTime.class));
        verify(answerRecordMapper).updateCorrect(eq(2L), eq(true), any(LocalDateTime.class));
        verify(answerRecordMapper, never()).updateCorrect(eq(3L), anyBoolean(), any());

        // 最新一条 11|4 按新答案判错，错题本写入 lastAnswer
        ArgumentCaptor<WrongQuestion> wrong = ArgumentCaptor.forClass(WrongQuestion.class);
        verify(wrongQuestionMapper).upsert(wrong.capture());
        assertEquals("11|4", wrong.getValue().getLastAnswer());
    }

    @Test
    void fillFixLatestNowCorrectRemovesWrongQuestion() {
        question.setAnswer("13|4");
        AnswerRecord latest = AnswerRecord.builder()
                .id(1L).sessionId(30L).userId(USER_ID).libraryId(LIBRARY_ID).questionId(QUESTION_ID)
                .userAnswer("12|4").correct(false).build();
        when(answerRecordMapper.selectByQuestionId(QUESTION_ID)).thenReturn(List.of(latest));

        service.fixAnswer(QUESTION_ID, "12;4");

        verify(questionMapper).updateAnswer(eq(QUESTION_ID), eq("12|4"), any(LocalDateTime.class));
        verify(answerRecordMapper).updateCorrect(eq(1L), eq(true), any(LocalDateTime.class));
        verify(wrongQuestionMapper).deleteByUserAndQuestion(USER_ID, QUESTION_ID);
        verify(wrongQuestionMapper, never()).upsert(any());
    }

    @Test
    void fillFixToPartialAnswerMakesWholeQuestionPending() {
        AnswerRecord wasCorrect = AnswerRecord.builder()
                .id(1L).sessionId(30L).userId(USER_ID).libraryId(LIBRARY_ID).questionId(QUESTION_ID)
                .userAnswer("12|4").correct(true).build();
        AnswerRecord wasWrong = AnswerRecord.builder()
                .id(2L).sessionId(30L).userId(USER_ID).libraryId(LIBRARY_ID).questionId(QUESTION_ID)
                .userAnswer("11|4").correct(false).build();
        when(answerRecordMapper.selectByQuestionId(QUESTION_ID))
                .thenReturn(List.of(wasCorrect, wasWrong));

        service.fixAnswer(QUESTION_ID, "12");   // 两空只填第 1 空 -> 12|，整题待补

        verify(questionMapper).updateAnswer(eq(QUESTION_ID), eq("12|"), any(LocalDateTime.class));
        verify(answerRecordMapper).updateCorrect(eq(1L), isNull(), any(LocalDateTime.class));
        verify(answerRecordMapper).updateCorrect(eq(2L), isNull(), any(LocalDateTime.class));

        ArgumentCaptor<QuestionAnswerLog> log = ArgumentCaptor.forClass(QuestionAnswerLog.class);
        verify(questionAnswerLogMapper).insert(log.capture());
        assertEquals("12|4", log.getValue().getOldAnswer());
        assertEquals("12|", log.getValue().getNewAnswer());

        // 整题待补后不再算错题，原错题记录移出
        verify(wrongQuestionMapper).deleteByUserAndQuestion(USER_ID, QUESTION_ID);
        verify(wrongQuestionMapper, never()).upsert(any());
    }

    @Test
    void fillFixRejectsTooManyPartsAllEmptyOrUnchanged() {
        BaseException tooMany = assertThrows(BaseException.class,
                () -> service.fixAnswer(QUESTION_ID, "1|2|3"));
        assertEquals("A0404", tooMany.getCode());
        assertEquals("本题只有 2 个空，答案却有 3 段", tooMany.getMessage());

        BaseException allEmpty = assertThrows(BaseException.class,
                () -> service.fixAnswer(QUESTION_ID, ";"));
        assertEquals("A0404", allEmpty.getCode());
        assertEquals("至少要填写一个空的答案", allEmpty.getMessage());

        BaseException same = assertThrows(BaseException.class,
                () -> service.fixAnswer(QUESTION_ID, "12|4"));
        assertEquals("A0405", same.getCode());

        verify(questionMapper, never()).updateAnswer(anyLong(), anyString(), any());
        verify(questionAnswerLogMapper, never()).insert(any());
    }

    @Test
    void fixBranchFollowsQuestionTypeNotLibraryType() {
        // 题库记成 choice、题目本身是 fill：按题目题型走填空分支（不会去做选项字母校验）
        when(libraryMapper.selectById(LIBRARY_ID)).thenReturn(Library.builder()
                .id(LIBRARY_ID).userId(USER_ID).title("混合")
                .questionType(QuestionTypeConstant.CHOICE).build());

        service.fixAnswer(QUESTION_ID, "12;5");

        verify(questionMapper).updateAnswer(eq(QUESTION_ID), eq("12|5"), any(LocalDateTime.class));
    }

    @Test
    void fillRecomputeTreatsFullWidthAsSame() {
        AnswerRecord fullWidth = AnswerRecord.builder()
                .id(1L).sessionId(30L).userId(USER_ID).libraryId(LIBRARY_ID).questionId(QUESTION_ID)
                .userAnswer("１２|５").correct(false).build();
        when(answerRecordMapper.selectByQuestionId(QUESTION_ID)).thenReturn(List.of(fullWidth));

        service.fixAnswer(QUESTION_ID, "12|5");

        verify(answerRecordMapper).updateCorrect(eq(1L), eq(true), any(LocalDateTime.class));
        verify(wrongQuestionMapper).deleteByUserAndQuestion(USER_ID, QUESTION_ID);
    }

    @Test
    void choiceFixKeepsLetterNormalizationAndOptionRangeCheck() {
        when(libraryMapper.selectById(LIBRARY_ID)).thenReturn(Library.builder()
                .id(LIBRARY_ID).userId(USER_ID).title("选择题")
                .questionType(QuestionTypeConstant.CHOICE).build());
        Question choice = Question.builder()
                .id(QUESTION_ID).libraryId(LIBRARY_ID).seq(1)
                .type(QuestionTypeConstant.CHOICE)
                .stem("选一个")
                .options("[{\"key\":\"A\",\"text\":\"甲\"},{\"key\":\"B\",\"text\":\"乙\"},"
                        + "{\"key\":\"C\",\"text\":\"丙\"}]")
                .answer("A")
                .build();
        when(questionMapper.selectById(QUESTION_ID)).thenReturn(choice);

        service.fixAnswer(QUESTION_ID, " c ");

        verify(questionMapper).updateAnswer(eq(QUESTION_ID), eq("C"), any(LocalDateTime.class));
        ArgumentCaptor<QuestionAnswerLog> log = ArgumentCaptor.forClass(QuestionAnswerLog.class);
        verify(questionAnswerLogMapper).insert(log.capture());
        assertEquals("A", log.getValue().getOldAnswer());
        assertEquals("C", log.getValue().getNewAnswer());

        BaseException outOfRange = assertThrows(BaseException.class,
                () -> service.fixAnswer(QUESTION_ID, "D"));
        assertEquals("A0404", outOfRange.getCode());
    }
}
