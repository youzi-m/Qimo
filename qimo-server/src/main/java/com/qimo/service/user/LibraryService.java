package com.qimo.service.user;

import com.qimo.common.result.PageResult;
import com.qimo.pojo.dto.LibraryQueryDTO;
import com.qimo.pojo.vo.LibraryDetailVO;
import com.qimo.pojo.vo.LibraryVO;

/** 题库业务。 */
public interface LibraryService {

    /**
     * 题库详情与预览。
     *
     * @param libraryId 题库 id
     * @param page      页码，从 1 开始，默认 1
     * @param size      每页题数，默认 100，上限 100
     * @return 题库信息与当前页题目
     */
    LibraryDetailVO getLibraryDetail(Long libraryId, Integer page, Integer size);

    /**
     * 题库卡片分页列表，按创建时间倒序。
     * <p>支持按名称模糊与创建日期范围筛选，条件之间为 AND。
     *
     * @param dto 分页与筛选条件
     * @return 满足条件的题库总数与当前页卡片
     */
    PageResult<LibraryVO> listLibraries(LibraryQueryDTO dto);

    /**
     * 删除整个题库，级联清理题目、答题记录、错题、修正日志与会话。
     * <p>进行中的会话一并删除，不要求先结束刷题；任务记录保留但置空关联。
     *
     * @param libraryId 题库 id
     */
    void deleteLibrary(Long libraryId);
}
