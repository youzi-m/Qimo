package com.qimo.service.wrong;

import com.qimo.common.result.PageResult;
import com.qimo.pojo.dto.PageQueryDTO;
import com.qimo.pojo.vo.WrongLibraryVO;
import com.qimo.pojo.vo.WrongQuestionPageVO;

/**
 * 错题服务（FR-WRONG-*）。
 * <p>规则落点：只有它写错题表（《02-架构设计》3.3）。
 * <p>注意：错题本按「道」计，统计页按「次」计，两处口径刻意不同（BR-WRONG-06）。
 */
public interface WrongService {

    /** 错题本左侧卡片：哪些题库有错题、各多少道（FR-WRONG-02） */
    PageResult<WrongLibraryVO> listLibraries(PageQueryDTO query);

    /** 某题库的错题清单（FR-WRONG-02） */
    WrongQuestionPageVO pageByLibrary(Long libraryId, Integer page, Integer size);

    /** 清空某题库的错题，不动答题流水（FR-WRONG-04） */
    void clearLibrary(Long libraryId);

    /** 把单道题移出错题本，物理删除（FR-WRONG-04） */
    void removeOne(Long questionId);

    /** 判错收录、答对移除（FR-WRONG-01、BR-WRONG-02） */
    void record(Long userId, Long libraryId, Long questionId, String lastAnswer, boolean correct);
}
