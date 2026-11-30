package com.qimo.service.statistics;

import com.qimo.common.result.PageResult;
import com.qimo.pojo.dto.PageQueryDTO;
import com.qimo.pojo.vo.StatDetailVO;
import com.qimo.pojo.vo.StatLibraryVO;

/**
 * 统计服务（FR-STAT-01），只读。
 * <p>全部按答题记录计（含重复作答），与错题本的按题口径刻意不同（BR-WRONG-06）。
 */
public interface StatisticsService {

    /** 统计页题库列表，按最近刷题时间倒序，未刷过的排最后（《04-接口设计》8.1） */
    PageResult<StatLibraryVO> listLibraries(PageQueryDTO query);

    /** 单库累计统计与错题次数排行（《04-接口设计》8.2） */
    StatDetailVO byLibrary(Long libraryId);
}
