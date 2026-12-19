package com.qimo.service.user.impl;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.common.result.PageResult;
import com.qimo.mapper.user.AnswerRecordMapper;
import com.qimo.mapper.user.LibraryMapper;
import com.qimo.pojo.dto.AnswerStatDTO;
import com.qimo.pojo.entity.Library;
import com.qimo.pojo.vo.StatDetailVO;
import com.qimo.pojo.vo.StatLibraryVO;
import com.qimo.pojo.vo.TopWrongVO;
import com.qimo.service.user.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** 统计业务实现。 */
@Service
public class StatisticsServiceImpl implements StatisticsService {

    /** 每页条数默认值，与 §5.3 / §7.1 保持一致；题库总量上限 200，不设上限 */
    private static final int DEFAULT_LIST_SIZE = 6;

    @Autowired
    private LibraryMapper libraryMapper;

    @Autowired
    private AnswerRecordMapper answerRecordMapper;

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

    /** 8.2 单库统计详情。 */
    @Override
    public StatDetailVO getLibraryDetail(Long libraryId) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BaseException(CodeEnum.UNAUTHORIZED);
        }

        // 1. 先查存在性，再判归属，两个错误码不同
        Library library = libraryMapper.selectById(libraryId);
        if (library == null) {
            throw new BaseException(CodeEnum.LIBRARY_NOT_FOUND);
        }
        if (!library.getUserId().equals(userId)) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 2. 一次聚合拿总数/答对/答错；无记录时 COUNT 仍返回一行 0
        AnswerStatDTO stat = answerRecordMapper.selectLibraryStat(userId, libraryId);

        // 3. 排行榜直接 join question 带出 seq，避免再按题目 id 回查
        List<TopWrongVO> topWrong = answerRecordMapper.selectTopWrongByLibrary(userId, libraryId);

        int totalAnswers = stat.getTotalAnswers();
        int correctCount = stat.getCorrectCount();
        int wrongCount = stat.getWrongCount();

        return StatDetailVO.builder()
                .libraryId(library.getId())
                .libraryTitle(library.getTitle())
                .totalAnswers(totalAnswers)
                .correctCount(correctCount)
                .wrongCount(wrongCount)
                .accuracy(calcAccuracy(correctCount, wrongCount))
                .topWrong(topWrong)
                .build();
    }

    /** 正确率 = round(答对 / (答对 + 答错) × 100)；未判分不计入；分母为 0 返回 0。 */
    private int calcAccuracy(int correctCount, int wrongCount) {
        long judged = (long) correctCount + wrongCount;
        if (judged == 0) {
            return 0;
        }
        return BigDecimal.valueOf((long) correctCount * 100)
                .divide(BigDecimal.valueOf(judged), 0, RoundingMode.HALF_UP)
                .intValue();
    }
}
