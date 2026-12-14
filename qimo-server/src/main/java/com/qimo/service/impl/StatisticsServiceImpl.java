package com.qimo.service.impl;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.common.result.PageResult;
import com.qimo.mapper.LibraryMapper;
import com.qimo.pojo.vo.StatLibraryVO;
import com.qimo.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/** 统计业务实现。 */
@Service
public class StatisticsServiceImpl implements StatisticsService {

    /** 每页条数默认值，与 §5.3 / §7.1 保持一致；题库总量上限 200，不设上限 */
    private static final int DEFAULT_LIST_SIZE = 6;

    @Autowired
    private LibraryMapper libraryMapper;

    /** 8.1 统计用题库列表。 */
    @Override
    public PageResult<StatLibraryVO> listLibraries(Integer page, Integer size) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BaseException(CodeEnum.UNAUTHORIZED);
        }

        // 1. 分页参数静默修正，与 §5.3 / §7.1 口径一致
        int currentPage = (page == null || page < 1) ? 1 : page;
        int pageSize = (size == null || size < 1) ? DEFAULT_LIST_SIZE : size;

        // 2. 先查总数；为 0 或页码越界时直接返回空页
        long total = libraryMapper.countByUserId(userId);
        long offset = (long) (currentPage - 1) * pageSize;
        if (offset >= total) {
            return PageResult.of(total, List.of());
        }

        // 3. 最近作答时间取 answer_record 最大值，从未作答回退到题库创建时间
        List<StatLibraryVO> list = libraryMapper.selectStatLibraries(userId, offset, pageSize);
        return PageResult.of(total, list);
    }
}
