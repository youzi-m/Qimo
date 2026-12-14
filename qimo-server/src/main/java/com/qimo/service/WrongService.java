package com.qimo.service;

import com.qimo.common.result.PageResult;
import com.qimo.pojo.dto.LibraryQueryDTO;
import com.qimo.pojo.vo.WrongLibraryVO;

/** 错题本业务。 */
public interface WrongService {

    /**
     * 错题库分页列表，按最近答错时间倒序。
     * <p>支持按题库名称模糊与创建日期范围筛选，条件之间为 AND。
     *
     * @param dto 分页与筛选条件
     * @return 满足条件的错题库总数与当前页卡片
     */
    PageResult<WrongLibraryVO> listWrongLibraries(LibraryQueryDTO dto);

    /**
     * 当前用户的错题总数，供侧栏徽标使用。
     *
     * @return 错题条数，一题一条
     */
    long countWrongQuestions();
}
