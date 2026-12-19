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
import com.qimo.mapper.user.QuestionAnswerLogMapper;
import com.qimo.mapper.user.QuestionMapper;
import com.qimo.mapper.user.SessionQuestionMapper;
import com.qimo.mapper.user.WrongQuestionMapper;
import com.qimo.pojo.entity.AnswerRecord;
import com.qimo.pojo.entity.Library;
import com.qimo.pojo.entity.Question;
import com.qimo.pojo.entity.QuestionAnswerLog;
import com.qimo.pojo.entity.WrongQuestion;
import com.qimo.pojo.vo.OptionVO;
import com.qimo.service.user.QuestionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** 题目业务实现。 */
@Slf4j
@Service
public class QuestionServiceImpl implements QuestionService {

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private LibraryMapper libraryMapper;

    @Autowired
    private AnswerRecordMapper answerRecordMapper;

    @Autowired
    private WrongQuestionMapper wrongQuestionMapper;

    @Autowired
    private QuestionAnswerLogMapper questionAnswerLogMapper;

    @Autowired
    private SessionQuestionMapper sessionQuestionMapper;

    /**
     * 删除单题。
     * <p>方法体全是数据库操作、无外部 IO，事务边界与方法边界一致，所以直接用注解。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteQuestion(Long questionId) {
        // 1. 查题目，不存在直接 A0201
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new BaseException(CodeEnum.QUESTION_NOT_FOUND);
        }

        // 2. 查所属题库，判归属
        Library library = libraryMapper.selectById(question.getLibraryId());
        if (library == null) {
            // 题库已删、题目是孤儿：没有业务价值，直接清理并告警，不报错
            log.warn("删除孤儿题目，questionId={}，libraryId={}",
                    questionId, question.getLibraryId());
            deleteCascade(questionId);
            return;
        }
        if (!library.getUserId().equals(UserContext.getUserId())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 3. 进行中会话里的题不能删；已结束会话不阻止
        if (sessionQuestionMapper.countInOngoingSession(questionId) > 0) {
            throw new BaseException(CodeEnum.STATUS_NOT_ALLOWED,
                    "该题正在刷题中，请先结束本次刷题");
        }

        // 4. 先删引用，再删主表，最后同步题库计数
        deleteCascade(questionId);
        libraryMapper.decrementQuestionCount(question.getLibraryId());

        log.info("删除题目，questionId={}，libraryId={}", questionId, question.getLibraryId());
    }

    /** 按依赖顺序清理该题的所有关联记录，最后删除题目本身。 */
    private void deleteCascade(Long questionId) {
        //删除答题记录
        answerRecordMapper.deleteByQuestionId(questionId);
        //删除错题
        wrongQuestionMapper.deleteByQuestionId(questionId);
        //删除修正日志
        questionAnswerLogMapper.deleteByQuestionId(questionId);
        //删除会话记录
        sessionQuestionMapper.deleteByQuestionId(questionId);
        //删除题目本身
        if (questionMapper.deleteById(questionId) != 1) {
            // 并发下已被别的请求删掉，抛异常让事务整体回滚
            throw new IllegalStateException("题目删除失败，questionId=" + questionId);
        }
    }

    /**
     * 修正标准答案。
     * <p>方法体全是数据库操作、无外部 IO，事务边界与方法边界一致。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void fixAnswer(Long questionId, String newAnswer) {
        // 1. 查题目，不存在直接 A0204
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new BaseException(CodeEnum.QUESTION_NOT_FOUND);
        }

        // 2. 查所属题库，判归属
        Library library = libraryMapper.selectById(question.getLibraryId());
        if (library == null) {
            throw new BaseException(CodeEnum.QUESTION_NOT_FOUND);
        }
        if (!library.getUserId().equals(UserContext.getUserId())) {
            throw new BaseException(CodeEnum.FORBIDDEN);
        }

        // 3. 按题目自身题型归一化并校验新答案（与提交作答一致看 question.type）：填空允许缺段，缺的空补待补
        String questionType = question.getType();
        String answer;
        if (QuestionTypeConstant.FILL.equals(questionType)) {
            int blankCount = FillAnswerUtil.countBlanks(question.getStem());
            answer = FillAnswerUtil.normalizeStandardAnswer(newAnswer, blankCount);
            if (answer == null) {
                throw new BaseException(CodeEnum.ANSWER_FORMAT_INVALID,
                        FillAnswerUtil.standardAnswerError(newAnswer, blankCount));
            }
        } else if (QuestionTypeConstant.CHOICE.equals(questionType)) {
            answer = ChooseAnswerUtil.normalize(newAnswer);
            if (answer != null && !withinOptions(question.getOptions(), answer)) {
                throw new BaseException(CodeEnum.ANSWER_FORMAT_INVALID, "答案超出本题选项范围");
            }
        } else {
             throw new BaseException(CodeEnum.QUESTION_TYPE_UNSUPPORTED);
        }
        if (answer == null) {
            throw new BaseException(CodeEnum.ANSWER_FORMAT_INVALID);
        }
        if (answer.equals(question.getAnswer())) {
            throw new BaseException(CodeEnum.ANSWER_SAME);
        }
        // 修正后仍有空段（全部为空已在上面拒绝）时整题待补，不再判分
        boolean judgeable = !QuestionTypeConstant.FILL.equals(questionType)
                || FillAnswerUtil.isComplete(answer);

        LocalDateTime now = LocalDateTime.now();

        // 4. 留痕：旧值 → 新值
        questionAnswerLogMapper.insert(QuestionAnswerLog.builder()
                .questionId(questionId)
                .oldAnswer(question.getAnswer())
                .newAnswer(answer)
                .operatorId(UserContext.getUserId())
                .editTime(now)
                .createTime(now)
                .build());

        // 5. 更新题目答案与修正时间
        if (questionMapper.updateAnswer(questionId, answer, now) != 1) {
            throw new IllegalStateException("答案更新失败，questionId=" + questionId);
        }

        // 6. 重算该题全部历史作答，只写翻转的记录；修正后整题待补时全部置为未判分
        List<AnswerRecord> records = answerRecordMapper.selectByQuestionId(questionId);
        for (AnswerRecord record : records) {
            Boolean correct = null;
            if (judgeable) {
                correct = QuestionTypeConstant.FILL.equals(questionType)
                        ? FillAnswerUtil.judge(record.getUserAnswer(), answer)
                        : ChooseAnswerUtil.judge(record.getUserAnswer(), answer);
            }
            if (!Objects.equals(record.getCorrect(), correct)) {
                answerRecordMapper.updateCorrect(record.getId(), correct, now);
            }
        }

        // 7. 错题库按最新一次作答结果同步
        if (!records.isEmpty()) {
            AnswerRecord latest = records.get(records.size() - 1);
            if (!judgeable) {
                // 修正后整题待补：不判对错，按待补题处理移出错题本
                wrongQuestionMapper.deleteByUserAndQuestion(latest.getUserId(), questionId);
            } else {
                boolean latestCorrect = QuestionTypeConstant.FILL.equals(questionType)
                        ? FillAnswerUtil.judge(latest.getUserAnswer(), answer)
                        : ChooseAnswerUtil.judge(latest.getUserAnswer(), answer);
                if (latestCorrect) {
                    wrongQuestionMapper.deleteByUserAndQuestion(latest.getUserId(), questionId);
                } else {
                    wrongQuestionMapper.upsert(WrongQuestion.builder()
                            .userId(latest.getUserId())
                            .libraryId(latest.getLibraryId())
                            .questionId(questionId)
                            .lastAnswer(latest.getUserAnswer())
                            .lastWrongTime(latest.getCreateTime())
                            .createTime(now)
                            .build());
                }
            }
        }

        log.info("修正答案，questionId={}，{} → {}，重算 {} 条记录",
                questionId, question.getAnswer(), answer, records.size());
    }

    /** 判断每个答案字母是否都出现在本题选项里。 */
    private boolean withinOptions(String optionsJson, String answer) {
        Set<String> keys = new HashSet<>();
        for (OptionVO option : OptionJson.parse(optionsJson)) {
            keys.add(option.getKey());
        }
        for (String key : answer.split(",")) {
            if (!keys.contains(key)) {
                return false;
            }
        }
        return true;
    }
}
