package com.qimo.service.library;

import com.qimo.common.result.PageResult;
import com.qimo.pojo.dto.PageQueryDTO;
import com.qimo.pojo.vo.LibraryDetailVO;
import com.qimo.pojo.vo.LibraryVO;

import java.util.List;

/**
 * 题库服务（FR-LIB-*、FR-FIX-*）。
 * <p>规则落点：答案修正写在这里，因为它改的是题目表（《02-架构设计》3.3）。
 */
public interface LibraryService {

    /** 题库卡片分页列表，按创建时间倒序（FR-LIB-01） */
    PageResult<LibraryVO> page(PageQueryDTO query);

    /** 题库详情与只读预览，不创建会话、不产生记录（FR-LIB-02） */
    LibraryDetailVO detail(Long libraryId, Integer page, Integer size);

    /** 删除题库，单事务按序硬删（FR-LIB-04） */
    void delete(Long libraryId);

    /** 删除单题，级联清理（FR-LIB-02） */
    void deleteQuestion(Long questionId);

    /** 修正标准答案并全量重算（FR-FIX-01） */
    void fixAnswer(Long questionId, String newAnswer);

    /** 导入成功后建题库与题目，供 UploadService 调用，不对外暴露 */
    Long createFromImport(Long userId, String title, List<?> questions);
}
