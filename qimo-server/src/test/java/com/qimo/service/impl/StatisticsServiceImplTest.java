package com.qimo.service.impl;

import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.common.result.PageResult;
import com.qimo.mapper.AnswerRecordMapper;
import com.qimo.mapper.LibraryMapper;
import com.qimo.pojo.dto.AnswerStatDTO;
import com.qimo.pojo.entity.Library;
import com.qimo.pojo.vo.StatDetailVO;
import com.qimo.pojo.vo.StatLibraryVO;
import com.qimo.pojo.vo.TopWrongVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StatisticsServiceImplTest {

    private LibraryMapper libraryMapper;
    private AnswerRecordMapper answerRecordMapper;
    private StatisticsServiceImpl service;

    @BeforeEach
    void setUp() {
        libraryMapper = mock(LibraryMapper.class);
        answerRecordMapper = mock(AnswerRecordMapper.class);
        service = new StatisticsServiceImpl();
        ReflectionTestUtils.setField(service, "libraryMapper", libraryMapper);
        ReflectionTestUtils.setField(service, "answerRecordMapper", answerRecordMapper);
        UserContext.set(7L, "WEB", "jti-1");
    }

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @Test
    void listLibrariesUsesDefaultPageSizeSix() {
        StatLibraryVO item = StatLibraryVO.builder()
                .libraryId(12L)
                .title("数学")
                .questionCount(20)
                .build();
        when(libraryMapper.countByUserId(7L)).thenReturn(2L);
        when(libraryMapper.selectStatLibraries(7L, 0L, 6)).thenReturn(List.of(item));

        PageResult<StatLibraryVO> result = service.listLibraries(null, null);

        assertEquals(2L, result.getTotal());
        assertEquals(List.of(item), result.getList());
        verify(libraryMapper).selectStatLibraries(7L, 0L, 6);
    }

    @Test
    void listLibrariesReturnsEmptyPageWhenOffsetOutsideTotal() {
        when(libraryMapper.countByUserId(7L)).thenReturn(2L);

        PageResult<StatLibraryVO> result = service.listLibraries(3, 1);

        assertEquals(2L, result.getTotal());
        assertTrue(result.getList().isEmpty());
        verify(libraryMapper, never()).selectStatLibraries(7L, 0L, 1);
    }

    @Test
    void listLibrariesRejectsAnonymousUser() {
        UserContext.clear();

        BaseException ex = assertThrows(BaseException.class,
                () -> service.listLibraries(null, null));

        assertEquals("A0102", ex.getCode());
        verifyNoInteractions(libraryMapper);
    }

    @ParameterizedTest
    @CsvSource({
            "100, 50, 50, 50",
            "1, 1, 2, 33",
            "3, 2, 1, 67",
            "0, 0, 0, 0"
    })
    void detailCalculatesAccuracy(int total, int correct, int wrong, int expectedAccuracy) {
        Library library = Library.builder().id(12L).userId(7L).title("数学复习资料").build();
        when(libraryMapper.selectById(12L)).thenReturn(library);
        when(answerRecordMapper.selectLibraryStat(7L, 12L)).thenReturn(AnswerStatDTO.builder()
                .totalAnswers(total).correctCount(correct).wrongCount(wrong).build());
        List<TopWrongVO> topWrong = List.of(
                TopWrongVO.builder().seq(12).count(5).build());
        when(answerRecordMapper.selectTopWrongByLibrary(7L, 12L)).thenReturn(topWrong);

        StatDetailVO result = service.getLibraryDetail(12L);

        assertEquals(12L, result.getLibraryId());
        assertEquals("数学复习资料", result.getLibraryTitle());
        assertEquals(total, result.getTotalAnswers());
        assertEquals(correct, result.getCorrectCount());
        assertEquals(wrong, result.getWrongCount());
        assertEquals(expectedAccuracy, result.getAccuracy());
        assertEquals(topWrong, result.getTopWrong());
        verify(answerRecordMapper).selectTopWrongByLibrary(7L, 12L);
    }

    @Test
    void detailRejectsToOtherUsersLibrary() {
        Library library = Library.builder().id(12L).userId(8L).title("别人的题库").build();
        when(libraryMapper.selectById(12L)).thenReturn(library);

        BaseException ex = assertThrows(BaseException.class,
                () -> service.getLibraryDetail(12L));

        assertEquals("A0303", ex.getCode());
        verifyNoInteractions(answerRecordMapper);
    }

    @Test
    void detailRejectsMissingLibrary() {
        when(libraryMapper.selectById(12L)).thenReturn(null);

        BaseException ex = assertThrows(BaseException.class,
                () -> service.getLibraryDetail(12L));

        assertEquals("A0203", ex.getCode());
        verifyNoInteractions(answerRecordMapper);
    }
}
