package com.qimo.service.user;

import com.qimo.common.result.PageResult;
import com.qimo.pojo.dto.LibraryQueryDTO;
import com.qimo.pojo.vo.WrongLibraryVO;
import com.qimo.pojo.vo.WrongQuestionPageVO;

/** 错题本业务。 */
public interface WrongService {

    /**
     * 错题库分页列表，按最近答错时间倒序。
     * <p>支持按题库名称模糊、题型与最近答错时间范围筛选，条件之间为 AND。
     *
     * @param dto 分页与筛选条件
     * @return 满足条件的错题库总数与当前页卡片
     */
    PageResult<WrongLibraryVO> listWrongLibraries(LibraryQueryDTO dto);

    /**
     * 清空某题库的错题库。
     * 只删错题记录，题库、题目、答题记录与刷题会话全部保留；幂等，清空后再调仍成功。
     *
     * @param libraryId 题库 id
     */
    void clearWrongLibrary(Long libraryId);

    /**
     * 某题库的错题清单，用于错题本右侧逐题浏览。
     * <p>题源是错题表而非题库全量题目：只返回该题库当前仍在错题库的题，按题库 seq 升序。
     * <p>size 默认 100、上限 100，page 小于 1 时按 1 处理。
     *
     * @param libraryId 题库 id
     * @param page      页码，从 1 开始
     * @param size      每页条数
     * @return 题库名、错题数、分页信息与当前页错题
     */
    WrongQuestionPageVO getWrongQuestions(Long libraryId, Integer page, Integer size);

    /**
     * 把单道题移出错题库。
     * 只删错题记录，题目与答题记录保留；幂等，该题已不在错题库时再调仍成功。
     *
     * @param questionId 题目 id
     */
    void removeWrongQuestion(Long questionId);

    /**
     * 当前用户的错题总数，供侧栏徽标使用。
     *
     * @return 错题条数，一题一条
     */
    long countWrongQuestions();
}
