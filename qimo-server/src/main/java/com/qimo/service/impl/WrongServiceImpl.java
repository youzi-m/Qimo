package com.qimo.service.impl;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.common.result.PageResult;
import com.qimo.mapper.WrongQuestionMapper;
import com.qimo.pojo.dto.LibraryQueryDTO;
import com.qimo.pojo.vo.WrongLibraryVO;
import com.qimo.service.WrongService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/** 错题本业务实现。 */
@Service
public class WrongServiceImpl implements WrongService {

    /** 每页条数默认值；不设上限，错题库数量受题库上限约束 */
    private static final int DEFAULT_LIST_SIZE = 6;

    @Autowired
    private WrongQuestionMapper wrongQuestionMapper;

    // ==================== 7.1 错题库列表 ====================

    /** 错题库分页列表，支持按题库名称模糊与创建日期筛选。 */
    @Override
    public PageResult<WrongLibraryVO> listWrongLibraries(LibraryQueryDTO queryDTO) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BaseException(CodeEnum.UNAUTHORIZED);
        }

        // 1. 日期先后校验，避免查出空结果却不知道为什么
        LocalDate startDate = queryDTO.getStartDate();
        LocalDate endDate = queryDTO.getEndDate();
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BaseException(CodeEnum.PARAM_INVALID, "开始日期不能晚于结束日期");
        }

        // 2. 分页参数只算一次，归一后写回 DTO，SQL 直接用
        int currentPage = (queryDTO.getPage() == null || queryDTO.getPage() < 1)
                ? 1 : queryDTO.getPage();
        int pageSize = (queryDTO.getSize() == null || queryDTO.getSize() < 1)
                ? DEFAULT_LIST_SIZE : queryDTO.getSize();
        currentPage = (currentPage - 1) * pageSize;
        queryDTO.setPage(currentPage);
        queryDTO.setSize(pageSize);

        // 3. 填充 userId，前端不传，只能从 JWT 取
        queryDTO.setUserId(userId);

        // 4. 先查总数，为 0 或页码越界时直接返回空页
        long total = wrongQuestionMapper.countWrongLibraries(queryDTO);
        if (currentPage >= total) {
            return PageResult.of(total, List.of());
        }

        // 5. 当前页错题库，按最近答错时间倒序
        List<WrongLibraryVO> wrongLibraries = wrongQuestionMapper.selectWrongLibraries(queryDTO);
        return PageResult.of(total, wrongLibraries);
    }

    // ==================== 7.5 错题总数 ====================

    /** 当前用户的错题总条数，供侧栏徽标使用。 */
    @Override
    public long countWrongQuestions() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BaseException(CodeEnum.UNAUTHORIZED);
        }
        return wrongQuestionMapper.countWrongQuestions(userId);
    }
}
