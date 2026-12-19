package com.qimo.service.user.impl;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.common.result.PageResult;
import com.qimo.json.OptionJson;
import com.qimo.mapper.user.LibraryMapper;
import com.qimo.mapper.user.QuestionMapper;
import com.qimo.mapper.user.WrongQuestionMapper;
import com.qimo.pojo.dto.LibraryQueryDTO;
import com.qimo.pojo.dto.WrongQuestionRow;
import com.qimo.pojo.entity.Library;
import com.qimo.pojo.entity.Question;
import com.qimo.pojo.vo.WrongLibraryVO;
import com.qimo.pojo.vo.WrongQuestionPageVO;
import com.qimo.pojo.vo.WrongQuestionVO;
import com.qimo.service.user.WrongService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 错题本业务实现。 */
@Slf4j
@Service
public class WrongServiceImpl implements WrongService {

    /** 每页条数默认值；不设上限，错题库数量受题库上限约束 */
    private static final int DEFAULT_LIST_SIZE = 6;

    /** 错题分页的每页条数默认值与上限 */
    private static final int DEFAULT_PAGE_SIZE = 100;
    private static final int MAX_PAGE_SIZE = 100;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private WrongQuestionMapper wrongQuestionMapper;

    @Autowired
    private LibraryMapper libraryMapper;

    // ==================== 7.1 错题库列表 ====================

    /** 错题库分页列表，支持按题库名称模糊、题型与最近答错时间范围筛选。 */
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

    // ==================== 7.2 删除某题库的错题库 ====================

    /** 清空某题库的错题库；题库本身保留。 */
    @Override
    public void clearWrongLibrary(Long libraryId) {
        // 1. 先查存在性，再判归属，两者错误码不同
        Library library = libraryMapper.selectById(libraryId);
        if (library == null) {
            throw new BaseException(CodeEnum.LIBRARY_NOT_FOUND);
        }
        if (!library.getUserId().equals(UserContext.getUserId())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 2. 只删错题记录；删除行数不参与判断，幂等
        int deleted = wrongQuestionMapper.deleteByUserAndLibrary(
                UserContext.getUserId(), libraryId);
        log.info("清空错题库，libraryId={}，删除 {} 条", libraryId, deleted);
    }

    // ==================== 7.3 删除单道错题 ====================

    /** 把单道题移出错题库；题目与答题记录保留。 */
    @Override
    public void removeWrongQuestion(Long questionId) {
        // 1. 查题目，不存在直接 A0204
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new BaseException(CodeEnum.QUESTION_NOT_FOUND);
        }

        // 2. 查所属题库，判归属；题库已删的孤儿题目直接清理，不报错
        Library library = libraryMapper.selectById(question.getLibraryId());
        if (library == null) {
            log.warn("移出孤儿错题，questionId={}，libraryId={}",
                    questionId, question.getLibraryId());
            wrongQuestionMapper.deleteByUserAndQuestion(UserContext.getUserId(), questionId);
            return;
        }
        if (!library.getUserId().equals(UserContext.getUserId())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 3. 只删错题记录；删除行数不参与判断，幂等
        int deleted = wrongQuestionMapper.deleteByUserAndQuestion(
                UserContext.getUserId(), questionId);
        log.info("移出错题，questionId={}，删除 {} 条", questionId, deleted);
    }


    // ==================== 7.4 某题库的错题列表 ====================

    /**
     * 某题库的错题清单。
     * <p>只返回该题库当前仍未消灭的错题，按题库内题号升序，并带上该题最后一次错误答案。
     */
    @Override
    public WrongQuestionPageVO getWrongQuestions(Long libraryId, Integer page, Integer size) {
        // 1. 先查存在性，再判归属，两者错误码不同
        Library library = libraryMapper.selectById(libraryId);
        if (library == null) {
            throw new BaseException(CodeEnum.LIBRARY_NOT_FOUND);
        }
        if (!library.getUserId().equals(UserContext.getUserId())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 2. 分页参数静默修正：越界不算用户错误
        int currentPage = (page == null || page < 1) ? 1 : page;
        int pageSize = (size == null || size < 1) ? DEFAULT_PAGE_SIZE
                : Math.min(size, MAX_PAGE_SIZE);

        // 3. 错题总数作分页总数；为 0 时直接返回空页，不必再查列表
        int wrongCount = wrongQuestionMapper.countWrongQuestionsByLibrary(
                UserContext.getUserId(), libraryId);
        if (wrongCount == 0) {
            return WrongQuestionPageVO.builder()
                    .libraryTitle(library.getTitle())
                    .wrongCount(0)
                    .page(currentPage)
                    .size(pageSize)
                    .list(List.of())
                    .build();
        }
        int offset = (currentPage - 1) * pageSize;
        // 4. 按题库 seq 升序分页取题
        List<WrongQuestionRow> rows = wrongQuestionMapper.selectWrongQuestionRows(
                UserContext.getUserId(), libraryId, offset, pageSize);

        // 5. 组装列表；选项 JSON 解析失败时返回空列表，不让单条脏数据拖垮整页
        List<WrongQuestionVO> items = new ArrayList<>(rows.size());
        for (WrongQuestionRow row : rows) {
            items.add(WrongQuestionVO.builder()
                    .questionId(row.getQuestionId())
                    .seq(row.getSeq())
                    .stem(row.getStem())
                    .type(row.getType())
                    .options(OptionJson.parse(row.getOptions()))
                    .lastWrongAnswer(row.getLastWrongAnswer())
                    .correctAnswer(row.getCorrectAnswer())
                    .build());
        }

        return WrongQuestionPageVO.builder()
                .libraryTitle(library.getTitle())
                .wrongCount(wrongCount)
                .page(currentPage)
                .size(pageSize)
                .list(items)
                .build();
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
