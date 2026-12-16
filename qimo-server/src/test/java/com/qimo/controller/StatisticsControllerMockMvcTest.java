package com.qimo.controller;

import com.qimo.common.result.PageResult;
import com.qimo.pojo.vo.StatDetailVO;
import com.qimo.pojo.vo.StatLibraryVO;
import com.qimo.pojo.vo.TopWrongVO;
import com.qimo.service.StatisticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class StatisticsControllerMockMvcTest {

    private StatisticsService statisticsService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        statisticsService = mock(StatisticsService.class);
        StatisticsController controller = new StatisticsController();
        ReflectionTestUtils.setField(controller, "statisticsService", statisticsService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void listLibrariesPassesPageAndSize() throws Exception {
        StatLibraryVO item = StatLibraryVO.builder()
                .libraryId(12L).title("数学复习资料").questionCount(20).build();
        when(statisticsService.listLibraries(2, 3))
                .thenReturn(PageResult.of(1L, List.of(item)));

        mockMvc.perform(get("/statistics/libraries").param("page", "2").param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].libraryId").value(12))
                .andExpect(jsonPath("$.data.list[0].title").value("数学复习资料"));

        verify(statisticsService).listLibraries(2, 3);
    }

    @Test
    void getLibraryDetailReturnsStatDetail() throws Exception {
        StatDetailVO detail = StatDetailVO.builder()
                .libraryId(12L)
                .libraryTitle("数学复习资料")
                .totalAnswers(100)
                .correctCount(50)
                .wrongCount(50)
                .accuracy(50)
                .topWrong(List.of(TopWrongVO.builder().seq(12).count(5).build()))
                .build();
        when(statisticsService.getLibraryDetail(12L)).thenReturn(detail);

        mockMvc.perform(get("/statistics/libraries/12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("0"))
                .andExpect(jsonPath("$.data.libraryTitle").value("数学复习资料"))
                .andExpect(jsonPath("$.data.totalAnswers").value(100))
                .andExpect(jsonPath("$.data.accuracy").value(50))
                .andExpect(jsonPath("$.data.topWrong[0].seq").value(12))
                .andExpect(jsonPath("$.data.topWrong[0].count").value(5));

        verify(statisticsService).getLibraryDetail(12L);
    }
}
