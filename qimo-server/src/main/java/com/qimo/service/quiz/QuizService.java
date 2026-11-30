package com.qimo.service.quiz;

import com.qimo.pojo.dto.QuizStartDTO;
import com.qimo.pojo.dto.SubmitAnswerDTO;
import com.qimo.pojo.vo.AnswerResultVO;
import com.qimo.pojo.vo.OrderSwitchVO;
import com.qimo.pojo.vo.QuizItemsVO;
import com.qimo.pojo.vo.QuizQuestionPageVO;
import com.qimo.pojo.vo.QuizResultVO;
import com.qimo.pojo.vo.QuizSessionVO;

/**
 * 刷题服务（FR-QUIZ-01~07、BR-SESSION-*）。
 * <p>规则落点：开始刷题与顺序写在这里，因为改的是会话与顺序表（《02-架构设计》3.3）。
 */
public interface QuizService {

    /**
     * 开始、继续或重做（FR-QUIZ-01/06/07）。
     * <p>不传 scope 为开始或续答；ALL 为全部重做；WRONG 为只做错题。
     */
    QuizSessionVO startOrResume(QuizStartDTO dto);

    /** 切换顺序，只重排未作答部分（FR-QUIZ-03、BR-SESSION-06） */
    OrderSwitchVO switchOrder(Long sessionId, String orderMode);

    /** 单题作答，服务端判分并落流水（FR-QUIZ-02） */
    AnswerResultVO answer(Long sessionId, SubmitAnswerDTO dto);

    /** 取某位置的题目，用于翻页、跳题与刷新恢复（《04-接口设计》6.4） */
    QuizQuestionPageVO question(Long sessionId, Integer position);

    /** 题号面板，全量返回每个位置的状态（《04-接口设计》6.5） */
    QuizItemsVO items(Long sessionId);

    /** 结束本次刷题，幂等（FR-QUIZ-05） */
    void finish(Long sessionId);

    /** 结果页统计（FR-QUIZ-05） */
    QuizResultVO result(Long sessionId);

    /** 答案修正后重算该题全部流水（BR-FIX-03） */
    void recalc(Long questionId, String newAnswer);
}
