package com.qimo.service.user;

import com.qimo.common.result.PageResult;
import com.qimo.pojo.vo.StatDetailVO;
import com.qimo.pojo.vo.StatLibraryVO;

/** 统计业务。 */
public interface StatisticsService {

    /**
     * 统计用题库列表。
     * <p>按最近一次作答时间倒序；从未作答的题库用创建时间参与排序。
     * <p>page 默认 1；size 默认 6，不设上限（题库总量上限 200）。
     *
     * @param page 页码，从 1 开始
     * @param size 每页条数
     * @return 题库总数与当前页条目
     */
    PageResult<StatLibraryVO> listLibraries(Integer page, Integer size);

    /**
     * 8.2 单库统计详情。
     * <p>统计按答题记录条数计；正确率分母是已判分次数。
     *
     * @param libraryId 题库 id
     * @return 题库统计与错题次数排行
     */
    StatDetailVO getLibraryDetail(Long libraryId);
}
