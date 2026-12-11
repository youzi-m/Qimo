package com.qimo.service.impl;

import com.qimo.common.constant.CodeEnum;
import com.qimo.common.context.UserContext;
import com.qimo.common.exception.BaseException;
import com.qimo.mapper.AnswerRecordMapper;
import com.qimo.mapper.LibraryMapper;
import com.qimo.mapper.QuestionAnswerLogMapper;
import com.qimo.mapper.QuestionMapper;
import com.qimo.mapper.SessionQuestionMapper;
import com.qimo.mapper.WrongQuestionMapper;
import com.qimo.pojo.entity.Library;
import com.qimo.pojo.entity.Question;
import com.qimo.service.QuestionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}
