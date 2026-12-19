package com.qimo.controller.user;

import com.qimo.common.result.PageResult;
import com.qimo.common.result.Result;
import com.qimo.pojo.vo.StatDetailVO;
import com.qimo.pojo.vo.StatLibraryVO;
import com.qimo.service.user.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 统计接口。 */
@RestController
@RequestMapping("/statistics")
public class StatisticsController {

    @Autowired
    private StatisticsService statisticsService;

    /** 8.1 统计用题库列表，按最近作答时间倒序。 */
    @GetMapping("/libraries")
    public Result<PageResult<StatLibraryVO>> listLibraries(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return Result.success(statisticsService.listLibraries(page, size));
    }

    /** 8.2 单库统计详情。 */
    @GetMapping("/libraries/{libraryId}")
    public Result<StatDetailVO> getLibraryDetail(@PathVariable("libraryId") Long libraryId) {
        return Result.success(statisticsService.getLibraryDetail(libraryId));
    }
}
