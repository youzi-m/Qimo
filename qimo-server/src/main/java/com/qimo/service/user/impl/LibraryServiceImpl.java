package com.qimo.service.user.impl;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.common.result.PageResult;
import com.qimo.json.OptionJson;
import com.qimo.mapper.user.AnswerRecordMapper;
import com.qimo.mapper.user.ImportTaskMapper;
import com.qimo.mapper.user.LibraryMapper;
import com.qimo.mapper.user.QuestionAnswerLogMapper;
import com.qimo.mapper.user.QuestionMapper;
import com.qimo.mapper.user.QuizSessionMapper;
import com.qimo.mapper.user.SessionQuestionMapper;
import com.qimo.mapper.user.WrongQuestionMapper;
import com.qimo.pojo.dto.LibraryQueryDTO;
import com.qimo.pojo.entity.Library;
import com.qimo.pojo.entity.Question;
import com.qimo.pojo.vo.LibraryDetailVO;
import com.qimo.pojo.vo.LibraryVO;
import com.qimo.pojo.vo.QuestionVO;
import com.qimo.service.user.LibraryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 题库业务实现。 */
@Slf4j
@Service
public class LibraryServiceImpl implements LibraryService {

    /** 题库列表每页条数默认值；不设上限，题库总量 200 天然封顶 */
    private static final int DEFAULT_LIST_SIZE = 6;

    /** 每页题数默认值与上限，与接口契约一致 */
    private static final int DEFAULT_PAGE_SIZE = 100;
    private static final int MAX_PAGE_SIZE = 100;

    @Autowired
    private LibraryMapper libraryMapper;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private QuizSessionMapper quizSessionMapper;

    @Autowired
    private SessionQuestionMapper sessionQuestionMapper;

    @Autowired
    private AnswerRecordMapper answerRecordMapper;

    @Autowired
    private WrongQuestionMapper wrongQuestionMapper;

    @Autowired
    private QuestionAnswerLogMapper questionAnswerLogMapper;

    @Autowired
    private ImportTaskMapper importTaskMapper;

    /**
     * 获取题库题目详情
     */
    @Override
    public LibraryDetailVO getLibraryDetail(Long libraryId, Integer page, Integer size) {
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

        // 3. 与列表共用同一条统计 SQL，传单个 id；count(*) 是 BIGINT，必须经 Number 取值
        List<Map<String, Object>> stats =
                questionMapper.countAnswerStatByLibraries(List.of(libraryId));
        // group by 在题库没有题目时不返回行，用空 Map 兜底，number() 取不到值自然得 0
        Map<String, Object> key = stats.isEmpty() ? Map.of() : stats.get(0);
        int total = number(key, "total");
        int withAnswer = number(key, "withAnswer");

        // 4. 题目按 seq 升序分页
        List<Question> questions = questionMapper.selectPageByLibrary(
                libraryId, (currentPage - 1) * pageSize, pageSize);

        // 5. 组装题目列表，选项 JSON 解析失败时返回空列表
        List<QuestionVO> items = new ArrayList<>(questions.size());
        for (Question question : questions) {
            items.add(QuestionVO.builder()
                    .id(question.getId())
                    .seq(question.getSeq())
                    .stem(question.getStem())
                    .type(question.getType())
                    .options(OptionJson.parse(question.getOptions()))
                    .answer(question.getAnswer())
                    .fixed(question.getAnswerEditTime() != null)
                    .build());
        }

        // 6. total 以实时统计为准，顺带核对冗余字段是否漏同步
        if (library.getQuestionCount() != null && library.getQuestionCount() != total) {
            log.warn("题库题目数冗余字段不一致，libraryId={}，question_count={}，实际={}",
                    libraryId, library.getQuestionCount(), total);
        }

        return LibraryDetailVO.builder()
                .id(library.getId())
                .title(library.getTitle())
                .total(total)
                .withAnswer(withAnswer)
                .withoutAnswer(total - withAnswer)
                .page(currentPage)
                .size(pageSize)
                .questions(items)
                .build();
    }

    /** 题库卡片分页列表，支持按名称模糊与创建日期筛选。 */
    @Override
    public PageResult<LibraryVO> listLibraries(LibraryQueryDTO queryDTO) {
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
        long total = libraryMapper.countLibraries(queryDTO);
        if (currentPage >= total) {
            return PageResult.of(total, List.of());
        }

        // 5. 当前页题库，按创建时间倒序
        List<Library> libraries = libraryMapper.selectPageByUser(queryDTO);

        // 6. 一次查询拿回本页所有题库的答案统计，避免 N+1
        Map<Long, Map<String, Object>> stats = new HashMap<>();
        if (!libraries.isEmpty()) {
            List<Long> ids = new ArrayList<>(libraries.size());
            for (Library library : libraries) {
                ids.add(library.getId());
            }
            for (Map<String, Object> row : questionMapper.countAnswerStatByLibraries(ids)) {
                stats.put(((Number) row.get("libraryId")).longValue(), row);
            }
        }

        // 7. 组装卡片
        List<LibraryVO> items = new ArrayList<>(libraries.size());
        for (Library library : libraries) {
            Map<String, Object> key = stats.get(library.getId());
            int questionCount = number(key, "total");
            int withAnswer = number(key, "withAnswer");

            items.add(LibraryVO.builder()
                    .id(library.getId())
                    .title(library.getTitle())
                    .questionType(library.getQuestionType())
                    .createTime(library.getCreateTime())
                    .questionCount(questionCount)
                    .withAnswerCount(withAnswer)
                    .withoutAnswerCount(questionCount - withAnswer)
                    .build());
        }

        return PageResult.of(total, items);
    }

    /** 从 Map 结果中取整数值；count(*) 返回 BIGINT，必须经 Number 中转。 */
    private int number(Map<String, Object> key, String column) {
        if (key == null) {
            return 0;
        }
        Object value = key.get(column);
        return value instanceof Number number ? number.intValue() : 0;
    }

    /**
     * 删除题库。
     * <p>方法体全是数据库操作、无外部 IO，事务边界与方法边界一致。
     * <p>级联顺序：修正日志 → 会话题目 → 答题记录 → 错题 → 会话 → 题目 → 题库 → 任务置空。
     * 前两步的子表没有 library_id，先用父表查出 id 再删。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteLibrary(Long libraryId) {
        // 1. 查题库，不存在直接 A0203
        Library library = libraryMapper.selectById(libraryId);
        if (library == null) {
            throw new BaseException(CodeEnum.LIBRARY_NOT_FOUND);
        }
        if (!library.getUserId().equals(UserContext.getUserId())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 2. 先取出子表 id：这两张表没有 library_id，只能靠父表反查
        List<Long> questionIds = questionMapper.selectIdsByLibrary(libraryId);
        List<Long> sessionIds = quizSessionMapper.selectIdsByLibrary(libraryId);

        // 3. 级联清理，先删子表再删父表
        if (!questionIds.isEmpty()) {
            questionAnswerLogMapper.deleteByQuestionIds(questionIds);
        }
        if (!sessionIds.isEmpty()) {
            sessionQuestionMapper.deleteBySessionIds(sessionIds);
        }
        answerRecordMapper.deleteByLibrary(libraryId);
        wrongQuestionMapper.deleteByLibrary(libraryId);
        quizSessionMapper.deleteByLibrary(libraryId);
        questionMapper.deleteByLibrary(libraryId);

        if (libraryMapper.deleteById(libraryId) != 1) {
            // 并发下已被别的请求删掉，抛异常让事务整体回滚
            throw new IllegalStateException("题库删除失败，libraryId=" + libraryId);
        }

        // 4. 任务记录保留，只置空关联
        importTaskMapper.clearLibraryId(libraryId);

        log.info("删除题库，libraryId={}，题目 {} 道，会话 {} 个",
                libraryId, questionIds.size(), sessionIds.size());
    }
}
