package com.qimo.service.impl;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.AnswerRecordMapper;
import com.qimo.mapper.QuestionMapper;
import com.qimo.mapper.QuizSessionMapper;
import com.qimo.mapper.SessionQuestionMapper;
import com.qimo.pojo.entity.QuizSession;
import com.qimo.pojo.entity.SessionQuestion;
import com.qimo.pojo.enums.OrderModeEnum;
import com.qimo.pojo.enums.SessionStatusEnum;
import com.qimo.pojo.vo.OrderSwitchVO;
import com.qimo.service.QuizService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 刷题业务实现。 */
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
                    .nextPosition(nextPosition(records, answered))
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
                .nextPosition(nextPosition(after, answered))
                .build();
    }

    /** 取未作答题目在题库里的原始题号，用于顺序模式排序。 */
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

    /** 第一道未作答的 position；全部答完返回 null。 */
    private Integer nextPosition(List<SessionQuestion> records, Set<Long> answered) {
        Integer next = null;
        for (SessionQuestion record : records) {
            if (!answered.contains(record.getQuestionId())
                    && (next == null || record.getPosition() < next)) {
                next = record.getPosition();
            }
        }
        return next;
    }
}
