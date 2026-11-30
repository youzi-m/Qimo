package com.qimo.controller.statistics;

import com.qimo.common.result.PageResult;
import com.qimo.common.result.Result;
import com.qimo.pojo.dto.PageQueryDTO;
import com.qimo.pojo.vo.StatDetailVO;
import com.qimo.pojo.vo.StatLibraryVO;
import com.qimo.service.statistics.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 统计接口（《04-接口设计》§8），只读。
 */
@RestController
@RequestMapping("/statistics")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    /** 统计页题库列表，按最近刷题时间排序（8.1） */
    @GetMapping("/libraries")
    public Result<PageResult<StatLibraryVO>> listLibraries(PageQueryDTO query) {
        return Result.success(statisticsService.listLibraries(query));
    }

    /** 单库累计统计与错题次数排行（8.2） */
    @GetMapping("/libraries/{libraryId}")
    public Result<StatDetailVO> byLibrary(@PathVariable Long libraryId) {
        return Result.success(statisticsService.byLibrary(libraryId));
    }
}
