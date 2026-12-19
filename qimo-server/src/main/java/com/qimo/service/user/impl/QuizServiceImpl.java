package com.qimo.service.user.impl;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.constant.QuestionTypeConstant;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.common.util.ChooseAnswerUtil;
import com.qimo.common.util.FillAnswerUtil;
import com.qimo.json.OptionJson;
import com.qimo.mapper.user.AnswerRecordMapper;
import com.qimo.mapper.user.LibraryMapper;
import com.qimo.mapper.user.QuestionMapper;
import com.qimo.mapper.user.QuizSessionMapper;
import com.qimo.mapper.user.SessionQuestionMapper;
import com.qimo.mapper.user.WrongQuestionMapper;
import com.qimo.pojo.dto.SubmitAnswerDTO;
import com.qimo.pojo.entity.AnswerRecord;
import com.qimo.pojo.entity.Library;
import com.qimo.pojo.entity.Question;
import com.qimo.pojo.entity.QuizSession;
import com.qimo.pojo.entity.SessionQuestion;
import com.qimo.pojo.entity.WrongQuestion;
import com.qimo.pojo.enums.OrderModeEnum;
import com.qimo.pojo.enums.QuestionStateEnum;
import com.qimo.pojo.enums.SessionStatusEnum;
import com.qimo.pojo.vo.ActiveSessionVO;
import com.qimo.pojo.vo.AnswerResultVO;
import com.qimo.pojo.vo.OrderSwitchVO;
import com.qimo.pojo.vo.QuizItemVO;
import com.qimo.pojo.vo.QuizItemsVO;
import com.qimo.pojo.vo.QuizQuestionPageVO;
import com.qimo.pojo.vo.QuizQuestionVO;
import com.qimo.pojo.vo.QuizResultVO;
import com.qimo.pojo.vo.QuizSessionVO;
import com.qimo.service.user.QuizService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 刷题业务实现。
 * <p>方法按接口编号排列：6.0 ～ 6.10；抽离的私有方法统一放在末尾。
 */
@Slf4j
@Service
public class QuizServiceImpl implements QuizService {

    @Autowired
    private QuizSessionMapper quizSessionMapper;

    @Autowired
    private SessionQuestionMapper sessionQuestionMapper;

    @Autowired
    private AnswerRecordMapper answerRecordMapper;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private LibraryMapper libraryMapper;

    @Autowired
    private WrongQuestionMapper wrongQuestionMapper;

    // ==================== 6.0 查询进行中会话 ====================

    /** 查当前用户的进行中会话；题库已删时按无会话处理。 */
    @Override
    public ActiveSessionVO getActiveSession() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BaseException(CodeEnum.UNAUTHORIZED);
        }
        QuizSession session = quizSessionMapper.selectOngoingByUser(userId);
        if (session == null) {
            return null;
        }

        Library library = libraryMapper.selectById(session.getLibraryId());
        if (library == null) {
            // 题库已删但会话还在，属于异常数据；不阻断，按无会话返回
            log.warn("进行中会话指向的题库已不存在，sessionId={}，libraryId={}",
                    session.getId(), session.getLibraryId());
            return null;
        }

        List<SessionQuestion> records = sessionQuestionMapper.selectBySession(session.getId());
        Set<Long> answered = new HashSet<>(
                answerRecordMapper.selectAnsweredQuestionIds(session.getId()));
        Integer position = firstUnansweredPosition(records, answered);
        if (position == null && !records.isEmpty()) {
            position = records.get(records.size() - 1).getPosition();
        }

        return ActiveSessionVO.builder()
                .sessionId(session.getId())
                .libraryId(library.getId())
                .libraryTitle(library.getTitle())
                .orderMode(OrderModeEnum.of(session.getOrderMode()).name())
                .total(session.getTotal())
                .currentPosition(position)
                .build();
    }

    // ==================== 6.1 切换出题顺序 ====================

    /**
     * 切换出题顺序。
     * <p>只重排未作答的题，已作答的位置不动；重复传当前模式不重新打乱。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderSwitchVO switchOrder(Long sessionId, String orderMode) {
        // 1. 校验参数
        OrderModeEnum target = OrderModeEnum.of(orderMode);
        if (target == null) {
            throw new BaseException(CodeEnum.ORDER_MODE_INVALID);
        }

        // 2. 查会话并校验
        QuizSession session = quizSessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BaseException(CodeEnum.SESSION_NOT_FOUND);
        }
        if (!session.getUserId().equals(UserContext.getUserId())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }
        if (!SessionStatusEnum.ONGOING.getCode().equals(session.getStatus())) {
            throw new BaseException(CodeEnum.SESSION_FINISHED);
        }

        // 3. 查出会话全部题目与已作答集合
        List<SessionQuestion> records = sessionQuestionMapper.selectBySession(sessionId);
        Set<Long> answered = new HashSet<>(
                answerRecordMapper.selectAnsweredQuestionIds(sessionId));

        // 4. 重复传当前模式：不重排，只重算 nextPosition
        if (target.getCode().equals(session.getOrderMode())) {
            return OrderSwitchVO.builder()
                    .orderMode(target.name())
                    .nextPosition(firstUnansweredPosition(records, answered))
                    .build();
        }

        // 5. 拆成两组：已作答位置固定，未作答待重排
        List<SessionQuestion> fixed = new ArrayList<>();
        List<SessionQuestion> movable = new ArrayList<>();
        for (SessionQuestion record : records) {
            if (answered.contains(record.getQuestionId())) {
                fixed.add(record);
            } else {
                movable.add(record);
            }
        }

        // 6. 未作答的按新顺序排
        if (target == OrderModeEnum.RANDOM) {
            Collections.shuffle(movable);
        } else {
            Map<Long, Integer> seqOf = loadSeq(movable);
            movable.sort(Comparator.comparingInt(r -> seqOf.getOrDefault(r.getQuestionId(), 0)));
        }

        // 7. 先删未作答的，再按空位顺序插回
        if (!movable.isEmpty()) {
            List<Long> ids = new ArrayList<>(movable.size());
            for (SessionQuestion record : movable) {
                ids.add(record.getQuestionId());
            }
            sessionQuestionMapper.deleteBySessionAndQuestions(sessionId, ids);

            // 空位 = 原有 position 里未被已作答占用的那些，按升序依次填
            Set<Integer> used = new HashSet<>();
            for (SessionQuestion record : fixed) {
                used.add(record.getPosition());
            }
            List<Integer> slots = new ArrayList<>(movable.size());
            for (SessionQuestion record : records) {
                if (!used.contains(record.getPosition())) {
                    slots.add(record.getPosition());
                }
            }
            Collections.sort(slots);

            List<SessionQuestion> inserts = new ArrayList<>(movable.size());
            for (int i = 0; i < movable.size(); i++) {
                inserts.add(SessionQuestion.builder()
                        .sessionId(sessionId)
                        .questionId(movable.get(i).getQuestionId())
                        .position(slots.get(i))
                        .build());
            }
            sessionQuestionMapper.insertBatch(inserts);
        }

        // 8. 更新会话模式
        quizSessionMapper.updateOrderMode(sessionId, target.getCode());

        // 9. 重排后位置已变，重新读一遍算 nextPosition
        List<SessionQuestion> after = sessionQuestionMapper.selectBySession(sessionId);

        log.info("切换出题顺序，sessionId={}，{} → {}，未作答 {} 题",
                sessionId, session.getOrderMode(), target.getCode(), movable.size());

        return OrderSwitchVO.builder()
                .orderMode(target.name())
                .nextPosition(firstUnansweredPosition(after, answered))
                .build();
    }

    // ==================== 6.2 开始、继续 ====================

    /**
     * 开始或继续刷题。
     * <p>整个方法在一个事务内：结束旧会话、建新会话、写顺序快照要么全成要么全不成。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuizSessionVO startQuiz(Long libraryId, String orderMode) {
        // 1. 校验顺序参数：即使续答会忽略它，非法值也要报错
        OrderModeEnum target = OrderModeEnum.of(orderMode);
        if (target == null) {
            throw new BaseException(CodeEnum.ORDER_MODE_INVALID);
        }

        // 2. 查题库并校验归属
        Library library = libraryMapper.selectById(libraryId);
        if (library == null) {
            throw new BaseException(CodeEnum.LIBRARY_NOT_FOUND);
        }
        Long userId = UserContext.getUserId();
        if (!library.getUserId().equals(userId)) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 3. 查该用户的进行中会话
        QuizSession ongoing = quizSessionMapper.selectOngoingByUser(userId);

        // 4. 同一题库 → 续答
        if (ongoing != null && ongoing.getLibraryId().equals(libraryId)) {
            return resume(ongoing, library);
        }

        // 5. 其它题库的会话 → 先结束，再走新建
        if (ongoing != null) {
            quizSessionMapper.finishOngoingByUser(userId, LocalDateTime.now());
            log.info("切换题库，结束旧会话，sessionId={}，libraryId={}",
                    ongoing.getId(), ongoing.getLibraryId());
        }

        // 6. 新建会话
        return create(userId, library, target, prepareAllQuestionIds(libraryId, target));
    }

    // ==================== 6.3 全部重做 ====================

    /**
     * 全部重做：结束旧会话后按题库全量新建。
     * <p>与 6.2 的区别只在「无条件结束旧会话」，题源与组装完全复用 create。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuizSessionVO redoAll(Long libraryId, String orderMode) {
        // 1. 顺序参数可选，不传默认顺序
        OrderModeEnum target = resolveOrderMode(orderMode);
        if (target == null) {
            throw new BaseException(CodeEnum.ORDER_MODE_INVALID);
        }

        // 2. 查题库并校验归属
        Library library = libraryMapper.selectById(libraryId);
        if (library == null) {
            throw new BaseException(CodeEnum.LIBRARY_NOT_FOUND);
        }
        Long userId = UserContext.getUserId();
        if (!library.getUserId().equals(userId)) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 3. 无条件结束该用户原有进行中会话，旧流水保留
        int finished = quizSessionMapper.finishOngoingByUser(userId, LocalDateTime.now());
        if (finished > 0) {
            log.info("全部重做，结束旧会话 {} 个，libraryId={}", finished, libraryId);
        }

        // 4. 按题库全量新建，判空与组装复用 create
        return create(userId, library, target, prepareAllQuestionIds(libraryId, target));
    }

    // ==================== 6.4 重做错题 ====================

    /** 重做错题：题源按是否传 sessionId 分两种，其余流程与全部重做一致。 */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuizSessionVO redoWrong(Long libraryId, Long sessionId, String orderMode) {
        // 1. 顺序参数可选
        OrderModeEnum target = resolveOrderMode(orderMode);
        if (target == null) {
            throw new BaseException(CodeEnum.ORDER_MODE_INVALID);
        }

        // 2. 查题库并校验归属
        Library library = libraryMapper.selectById(libraryId);
        if (library == null) {
            throw new BaseException(CodeEnum.LIBRARY_NOT_FOUND);
        }
        Long userId = UserContext.getUserId();
        if (!library.getUserId().equals(userId)) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 3. 取题源；两条 SQL 都按 seq 升序返回，Java 不再排序
        List<Long> questionIds;
        if (sessionId != null) {
            // 结果页入口：校验来源会话
            QuizSession source = quizSessionMapper.selectById(sessionId);
            if (source == null) {
                throw new BaseException(CodeEnum.SESSION_NOT_FOUND);
            }
            if (!source.getUserId().equals(userId)) {
                throw new BaseException(CodeEnum.FORBIDDEN);
            }
            if (!SessionStatusEnum.ONGOING.getCode().equals(source.getStatus())) {
                throw new BaseException(CodeEnum.SESSION_FINISHED);
            }
            if (!source.getLibraryId().equals(libraryId)) {
                throw new BaseException(CodeEnum.FORBIDDEN);
            }
            // 本会话答错且仍在错题库
            questionIds = wrongQuestionMapper.selectRedoQuestionIds(userId, sessionId);
        } else {
            // 错题本入口：该题库当前错题库
            questionIds = wrongQuestionMapper.selectQuestionIdsByLibrary(userId, libraryId);
        }

        // 4. 题源为空：与「题库为空」区分开
        if (questionIds.isEmpty()) {
            throw new BaseException(CodeEnum.NO_WRONG_QUESTION);
        }

        // 5. 结束该用户原有进行中会话，旧流水保留
        quizSessionMapper.finishOngoingByUser(userId, LocalDateTime.now());

        // 6. 随机模式打乱；顺序模式直接用 SQL 的 seq 升序
        if (target == OrderModeEnum.RANDOM) {
            Collections.shuffle(questionIds);
        }
        return create(userId, library, target, questionIds);
    }

    // ==================== 6.5 会话详情 ====================

    /**
     * 查会话详情。
     * <p>只读接口，不加事务；刷新页面和「返回刷题」都用它，避免误开新局。
     */
    @Override
    public QuizSessionVO getSessionDetail(Long sessionId) {
        // 1. 查会话
        QuizSession session = quizSessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BaseException(CodeEnum.SESSION_NOT_FOUND);
        }

        // 2. 判归属
        if (!session.getUserId().equals(UserContext.getUserId())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 3. 判状态：已结束的会话不返回数据
        if (!SessionStatusEnum.ONGOING.getCode().equals(session.getStatus())) {
            throw new BaseException(CodeEnum.SESSION_FINISHED);
        }

        // 4. 查题库：页面标题要用；题库已删说明数据异常
        Library library = libraryMapper.selectById(session.getLibraryId());
        if (library == null) {
            throw new BaseException(CodeEnum.LIBRARY_NOT_FOUND);
        }

        // 5. 算当前题号：第一道未作答，全答完取最后一题
        List<SessionQuestion> records = sessionQuestionMapper.selectBySession(sessionId);
        Set<Long> answered = new HashSet<>(
                answerRecordMapper.selectAnsweredQuestionIds(sessionId));
        Integer position = firstUnansweredPosition(records, answered);
        if (position == null && !records.isEmpty()) {
            position = records.get(records.size() - 1).getPosition();
        }
        if (position == null) {
            throw new BaseException(CodeEnum.LIBRARY_EMPTY);
        }

        // 6. resumed 传 null 表示没有创建语义
        return buildSessionVO(session, library, position, null);
    }

    // ==================== 6.6 提交作答 ====================

    /**
     * 提交作答。
     * <p>答错不是错误：一律正常返回，对错看 correct。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AnswerResultVO submitAnswer(Long sessionId, SubmitAnswerDTO dto) {
        // 1. 查会话并校验
        QuizSession session = quizSessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BaseException(CodeEnum.SESSION_NOT_FOUND);
        }
        Long userId = UserContext.getUserId();
        if (!session.getUserId().equals(userId)) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }
        if (!SessionStatusEnum.ONGOING.getCode().equals(session.getStatus())) {
            throw new BaseException(CodeEnum.SESSION_FINISHED);
        }

        // 2. 校验题目属于本次会话
        Long questionId = dto.getQuestionId();
        if (sessionQuestionMapper.selectBySessionAndQuestion(sessionId, questionId) == null) {
            throw new BaseException(CodeEnum.QUESTION_NOT_IN_SESSION);
        }

        // 3. 先取题：填空题按空位数校验作答，选择题仍走字母答案规则
        Question question = loadQuestion(questionId);
        String userAnswer;
        if (QuestionTypeConstant.FILL.equals(question.getType())) {
            int blankCount = FillAnswerUtil.countBlanks(question.getStem());
            userAnswer = FillAnswerUtil.normalizeUserAnswer(dto.getUserAnswer(), blankCount);
            if (userAnswer == null) {
                // 带上具体原因（段数不对 / 第 N 空没填 / 超长），前端直接提示
                throw new BaseException(CodeEnum.ANSWER_FORMAT_INVALID,
                        FillAnswerUtil.userAnswerError(dto.getUserAnswer(), blankCount));
            }
        } else {
            // 选择题：答案只允许字母与分隔符，出现其他字符说明传了脏数据
            if (!ChooseAnswerUtil.isLegal(dto.getUserAnswer())) {
                throw new BaseException(CodeEnum.ANSWER_FORMAT_INVALID);
            }
            userAnswer = ChooseAnswerUtil.normalize(dto.getUserAnswer());
            if (userAnswer == null) {
                throw new BaseException(CodeEnum.ANSWER_FORMAT_INVALID);
            }
        }

        // 4. 已作答过则直接返回首次结果，不产生新记录
        AnswerRecord existing = answerRecordMapper.selectBySessionAndQuestion(sessionId, questionId);
        if (existing != null) {
            return buildAnswerResult(existing, question);
        }

        // 5. 判分：待补答案的题不判分；填空必须所有空都有标准答案才可判分
        boolean judgeable = isJudgeable(question);
        Boolean correct = null;
        if (judgeable) {
            correct = QuestionTypeConstant.FILL.equals(question.getType())
                    ? FillAnswerUtil.judge(userAnswer, question.getAnswer())
                    : ChooseAnswerUtil.judge(userAnswer, question.getAnswer());
        }

        // 7. 落答题记录；并发重复提交时返回首次结果
        LocalDateTime now = LocalDateTime.now();
        AnswerRecord record = AnswerRecord.builder()
                .sessionId(sessionId)
                .userId(userId)
                .libraryId(session.getLibraryId())
                .questionId(questionId)
                .userAnswer(userAnswer)
                .correct(correct)
                .createTime(now)
                .updateTime(now)
                .build();
        try {
            if (answerRecordMapper.insert(record) != 1) {
                throw new IllegalStateException("答题记录写入失败，questionId=" + questionId);
            }
        } catch (DuplicateKeyException ex) {
            // 并发下已被另一请求写入，返回首次结果，不重复计分
            AnswerRecord first = answerRecordMapper.selectBySessionAndQuestion(
                    sessionId, questionId);
            if (first == null) {
                throw ex;
            }
            return buildAnswerResult(first, question);
        }

        // 8. 同步错题库：判对移出，判错收录；未判分两者都不动
        if (Boolean.TRUE.equals(correct)) {
            wrongQuestionMapper.deleteByUserAndQuestion(userId, questionId);
        } else if (Boolean.FALSE.equals(correct)) {
            wrongQuestionMapper.upsert(WrongQuestion.builder()
                    .userId(userId)
                    .libraryId(session.getLibraryId())
                    .questionId(questionId)
                    .lastAnswer(userAnswer)
                    .lastWrongTime(now)
                    .createTime(now)
                    .build());
        }

        return buildAnswerResult(record, question);
    }

    // ==================== 6.7 取题 ====================

    /** 取指定位置的题；不校验会话状态，回看也要能取到。 */
    @Override
    public QuizQuestionPageVO getQuestionAt(Long sessionId, Integer position) {
        // 1. 查会话并校验归属
        QuizSession session = quizSessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BaseException(CodeEnum.SESSION_NOT_FOUND);
        }
        if (!session.getUserId().equals(UserContext.getUserId())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 2. 按位置查顺序记录，查不到说明越界
        if (sessionQuestionMapper.selectBySessionAndPosition(sessionId, position) == null) {
            throw new BaseException(CodeEnum.POSITION_OUT_OF_RANGE);
        }

        // 3. 查题库，只需要标题
        Library library = libraryMapper.selectById(session.getLibraryId());
        if (library == null) {
            throw new BaseException(CodeEnum.LIBRARY_NOT_FOUND);
        }

        // 4. 题目与作答状态复用 buildQuestion，与 6.2 / 6.5 口径一致
        return QuizQuestionPageVO.builder()
                .libraryTitle(library.getTitle())
                .orderMode(OrderModeEnum.of(session.getOrderMode()).name())
                .total(session.getTotal())
                .question(buildQuestion(sessionId, position))
                .build();
    }

    // ==================== 6.8 题号面板 ====================

    /** 题号面板：两次查询组装全部格子，避免逐题 N+1。 */
    @Override
    public QuizItemsVO getSessionItems(Long sessionId) {
        // 1. 查会话并校验归属；不校验状态，回看也要能打开面板
        QuizSession session = quizSessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BaseException(CodeEnum.SESSION_NOT_FOUND);
        }
        if (!session.getUserId().equals(UserContext.getUserId())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 2. 一次取出每个位置的题目
        List<Map<String, Object>> rows = questionMapper.selectPositionWithQuestion(sessionId);

        // 3. 一次取出作答结果，按 questionId 建索引
        Set<Long> answered = new HashSet<>();
        Map<Long, Boolean> correctOf = new HashMap<>();
        for (AnswerRecord record : answerRecordMapper.selectBySession(sessionId)) {
            answered.add(record.getQuestionId());
            correctOf.put(record.getQuestionId(), record.getCorrect());
        }

        // 4. 组装格子：先判答没答，再判未判分，最后判对错
        List<QuizItemVO> items = new ArrayList<>(rows.size());
        for (Map<String, Object> row : rows) {
            Long questionId = ((Number) row.get("questionId")).longValue();
            String answer = (String) row.get("answer");
            String type = (String) row.get("type");

            String state;
            if (!answered.contains(questionId)) {
                state = QuestionStateEnum.UNANSWERED.name();
            } else if (correctOf.get(questionId) == null) {
                state = QuestionStateEnum.UNJUDGED.name();
            } else if (Boolean.TRUE.equals(correctOf.get(questionId))) {
                state = QuestionStateEnum.CORRECT.name();
            } else {
                state = QuestionStateEnum.WRONG.name();
            }

            items.add(QuizItemVO.builder()
                    .position(((Number) row.get("position")).intValue())
                    .state(state)
                    .multiple(QuestionTypeConstant.CHOICE.equals(type) && isMultiple(answer))
                    .build());
        }

        return QuizItemsVO.builder()
                .total(items.size())
                .items(items)
                .build();
    }

    // ==================== 6.9 结果 ====================

    /** 结果页统计；不校验会话状态，进行中也能看。 */
    @Override
    public QuizResultVO getSessionResult(Long sessionId) {
        // 1. 查会话并校验归属
        QuizSession session = quizSessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BaseException(CodeEnum.SESSION_NOT_FOUND);
        }
        Long userId = UserContext.getUserId();
        if (!session.getUserId().equals(userId)) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 2. 查题库，取标题
        Library library = libraryMapper.selectById(session.getLibraryId());
        if (library == null) {
            throw new BaseException(CodeEnum.LIBRARY_NOT_FOUND);
        }

        // 3. 四个统计量
        int total = session.getTotal();
        int correctCount = answerRecordMapper.countCorrectBySession(sessionId);
        int wrongCount = answerRecordMapper.countWrongBySession(sessionId);
        int unjudgedCount = questionMapper.countUnjudgedBySession(sessionId);
        int redoWrongCount = wrongQuestionMapper.countRedoWrong(userId, sessionId);

        // 4. 正确率：分母剔除待补答案题，未作答按 0 分计
        int denominator = total - unjudgedCount;
        int accuracy = denominator <= 0
                ? 0
                : (int) Math.round(correctCount * 100.0 / denominator);

        return QuizResultVO.builder()
                .sessionId(sessionId)
                .libraryId(library.getId())
                .libraryTitle(library.getTitle())
                .total(total)
                .correctCount(correctCount)
                .wrongCount(wrongCount)
                .redoWrongCount(redoWrongCount)
                .unjudgedCount(unjudgedCount)
                .accuracy(accuracy)
                .createTime(session.getCreateTime()
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd")))
                .build();
    }

    // ==================== 6.10 结束练习 ====================

    /** 结束会话；幂等，已结束也返回成功。 */
    @Override
    public void finishSession(Long sessionId) {
        // 1. 查会话并校验归属
        QuizSession session = quizSessionMapper.selectById(sessionId);
        if (session == null) {
            throw new BaseException(CodeEnum.SESSION_NOT_FOUND);
        }
        if (!session.getUserId().equals(UserContext.getUserId())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 2. 已结束直接返回，保证幂等
        if (!SessionStatusEnum.ONGOING.getCode().equals(session.getStatus())) {
            log.info("会话已结束，跳过，sessionId={}", sessionId);
            return;
        }

        // 3. 只改进行中的；并发下改到 0 行也算成功
        if (quizSessionMapper.finishById(sessionId, LocalDateTime.now()) != 1) {
            log.info("会话已被并发结束，sessionId={}", sessionId);
        }
    }

    // ==================== 私有方法 ====================

    /** 顺序参数可空：不传按顺序处理，传了则解析，非法返回 null。 */
    private OrderModeEnum resolveOrderMode(String orderMode) {
        if (orderMode == null || orderMode.isBlank()) {
            return OrderModeEnum.SEQUENTIAL;
        }
        return OrderModeEnum.of(orderMode);
    }

    /** 续答：返回第一道未作答的题，全部答完返回最后一题。 */
    private QuizSessionVO resume(QuizSession session, Library library) {
        List<SessionQuestion> records = sessionQuestionMapper.selectBySession(session.getId());
        Set<Long> answered = new HashSet<>(
                answerRecordMapper.selectAnsweredQuestionIds(session.getId()));

        Integer position = firstUnansweredPosition(records, answered);
        if (position == null && !records.isEmpty()) {
            position = records.get(records.size() - 1).getPosition();
        }
        if (position == null) {
            throw new BaseException(CodeEnum.LIBRARY_EMPTY);
        }

        return buildSessionVO(session, library, position, true);
    }

    /**
     * 新建会话。
     * <p>questionIds 由调用方按出题顺序准备好，本方法只按顺序写快照。
     */
    private QuizSessionVO create(Long userId, Library library, OrderModeEnum target,
                                 List<Long> questionIds) {
        if (questionIds.isEmpty()) {
            throw new BaseException(CodeEnum.LIBRARY_EMPTY);
        }
        int total = questionIds.size();

        LocalDateTime now = LocalDateTime.now();
        QuizSession session = QuizSession.builder()
                .userId(userId)
                .libraryId(library.getId())
                .status(SessionStatusEnum.ONGOING.getCode())
                .orderMode(target.getCode())
                .total(total)
                .createTime(now)
                .build();
        if (quizSessionMapper.insert(session) != 1 || session.getId() == null) {
            throw new IllegalStateException("创建会话失败");
        }

        List<SessionQuestion> records = new ArrayList<>(questionIds.size());
        for (int i = 0; i < questionIds.size(); i++) {
            records.add(SessionQuestion.builder()
                    .sessionId(session.getId())
                    .questionId(questionIds.get(i))
                    .position(i + 1)
                    .build());
        }
        sessionQuestionMapper.insertBatch(records);

        log.info("新建会话，sessionId={}，libraryId={}，{} 题，{}",
                session.getId(), library.getId(), total, target.name());

        return buildSessionVO(session, library, 1, false);
    }

    /**
     * 按题库全量准备题目 id：SEQUENTIAL 保持 seq 升序，RANDOM 打乱。
     * <p>selectSeqByLibrary 已在 SQL 里按 seq 升序返回。
     */
    private List<Long> prepareAllQuestionIds(Long libraryId, OrderModeEnum target) {
        List<Long> ids = new ArrayList<>();
        for (Map<String, Object> row : questionMapper.selectSeqByLibrary(libraryId)) {
            ids.add(((Number) row.get("id")).longValue());
        }
        if (target == OrderModeEnum.RANDOM) {
            Collections.shuffle(ids);
        }
        return ids;
    }

    /** 组装返回：会话摘要 + 指定位置的题目。 */
    private QuizSessionVO buildSessionVO(QuizSession session, Library library,
                                         Integer position, Boolean resumed) {
        return QuizSessionVO.builder()
                .sessionId(session.getId())
                .libraryId(library.getId())
                .libraryTitle(library.getTitle())
                .total(session.getTotal())
                .currentPosition(position)
                .orderMode(OrderModeEnum.of(session.getOrderMode()).name())
                .resumed(resumed)
                .question(position == null ? null : buildQuestion(session.getId(), position))
                .build();
    }

    /** 按会话位置取题并组装，未作答时不返回标准答案。 */
    private QuizQuestionVO buildQuestion(Long sessionId, Integer position) {
        Question question = questionMapper.selectBySessionPosition(sessionId, position);
        if (question == null) {
            throw new BaseException(CodeEnum.DATA_INCONSISTENT);
        }

        // 唯一键保证一题一答：查到即答过，查不到即未答
        AnswerRecord record = answerRecordMapper.selectBySessionAndQuestion(
                sessionId, question.getId());
        boolean answered = record != null;

        // 未作答时这三项必须为空，避免作答前看到正确答案
        String myAnswer = null;
        String standardAnswer = null;
        Boolean correct = null;
        boolean judgeable = isJudgeable(question);
        if (answered) {
            myAnswer = record.getUserAnswer();
            standardAnswer = judgeable ? question.getAnswer() : null;
            correct = judgeable ? record.getCorrect() : null;
        }

        return QuizQuestionVO.builder()
                .id(question.getId())
                .seq(question.getSeq())
                .stem(question.getStem())
                .type(question.getType())
                .options(OptionJson.parse(question.getOptions()))
                .multiple(QuestionTypeConstant.CHOICE.equals(question.getType())
                        && isMultiple(question.getAnswer()))
                .judgeable(judgeable)
                .myAnswer(myAnswer)
                .standardAnswer(standardAnswer)
                .correct(correct)
                .build();
    }

    /** 组装作答结果；待补答案的题不返回正确答案。 */
    private AnswerResultVO buildAnswerResult(AnswerRecord record, Question question) {
        boolean judgeable = isJudgeable(question);
        return AnswerResultVO.builder()
                .judgeable(judgeable)
                .correct(judgeable ? record.getCorrect() : null)
                .userAnswer(record.getUserAnswer())
                .standardAnswer(judgeable ? question.getAnswer() : null)
                .build();
    }

    /** 可判分：选择题有标准答案即可；填空必须所有空都有标准答案，任一空待补则整题不判分。 */
    private boolean isJudgeable(Question question) {
        if (QuestionTypeConstant.FILL.equals(question.getType())) {
            return FillAnswerUtil.isComplete(question.getAnswer());
        }
        return question.getAnswer() != null;
    }

    /** 按 id 查题目，查不到说明数据异常。 */
    private Question loadQuestion(Long questionId) {
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new BaseException(CodeEnum.DATA_INCONSISTENT);
        }
        return question;
    }

    /** 推导是否多选：答案含逗号即为多选，其余一律单选。 */
    private boolean isMultiple(String answer) {
        return answer != null && answer.contains(",");
    }

    /** 第一道未作答的 position；全部答完返回 null。 */
    private Integer firstUnansweredPosition(List<SessionQuestion> records, Set<Long> answered) {
        Integer next = null;
        for (SessionQuestion record : records) {
            if (!answered.contains(record.getQuestionId())
                    && (next == null || record.getPosition() < next)) {
                next = record.getPosition();
            }
        }
        return next;
    }

    /** 取题目在题库里的原始题号，用于顺序模式排序。 */
    private Map<Long, Integer> loadSeq(List<SessionQuestion> records) {
        Map<Long, Integer> seqOf = new HashMap<>();
        if (records.isEmpty()) {
            return seqOf;
        }
        List<Long> ids = new ArrayList<>(records.size());
        for (SessionQuestion record : records) {
            ids.add(record.getQuestionId());
        }
        for (Map<String, Object> row : questionMapper.selectSeqByIds(ids)) {
            seqOf.put(((Number) row.get("id")).longValue(),
                    ((Number) row.get("seq")).intValue());
        }
        return seqOf;
    }
}
