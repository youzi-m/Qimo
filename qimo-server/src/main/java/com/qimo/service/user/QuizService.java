package com.qimo.service.user;

import com.qimo.pojo.dto.SubmitAnswerDTO;
import com.qimo.pojo.vo.ActiveSessionVO;
import com.qimo.pojo.vo.AnswerResultVO;
import com.qimo.pojo.vo.OrderSwitchVO;
import com.qimo.pojo.vo.QuizItemsVO;
import com.qimo.pojo.vo.QuizResultVO;
import com.qimo.pojo.vo.QuizQuestionPageVO;
import com.qimo.pojo.vo.QuizSessionVO;

/** 刷题业务。 */
public interface QuizService {

    /**
     * 切换出题顺序，只重排未作答的题。
     * <p>已作答的题位置不变；重复传当前模式不重新打乱，只重算 nextPosition。
     *
     * @param sessionId 会话 id
     * @param orderMode SEQUENTIAL / RANDOM
     * @return 切换后的模式与应跳到的位置
     */
    OrderSwitchVO switchOrder(Long sessionId, String orderMode);

    /**
     * 开始或继续刷题。
     * <p>同一题库有进行中会话则续答；其它题库的进行中会话先置为已结束再新建。
     *
     * @param libraryId 题库 id
     * @param orderMode SEQUENTIAL / RANDOM
     * @return 会话信息与当前题目
     */
    QuizSessionVO startQuiz(Long libraryId, String orderMode);

    /**
     * 查当前用户的进行中会话。
     *
     * @return 进行中会话摘要；无会话或题库已删时返回 null
     */
    ActiveSessionVO getActiveSession();

    /**
     * 查会话详情，用于刷新恢复、深链和「返回刷题」。
     * <p>只读：不创建会话、不改变进度。
     *
     * @param sessionId 会话 id
     * @return 会话状态与当前题目
     */
    QuizSessionVO getSessionDetail(Long sessionId);

    /**
     * 提交一道题的作答，服务端判分并落库。
     * <p>重复提交同一题返回首次结果，不产生新记录。
     *
     * @param sessionId 会话 id
     * @param dto       题目 id 与用户作答
     * @return 判分结果
     */
    AnswerResultVO submitAnswer(Long sessionId, SubmitAnswerDTO dto);

    /**
     * 取会话内指定位置的题目，用于翻页、跳题与刷新恢复。
     * <p>不校验会话状态：看到结果页时会话仍未结束，回看题目也要能取到。
     *
     * @param sessionId 会话 id
     * @param position  会话内位置，从 1 起
     * @return 题目与页面标题
     */
    QuizQuestionPageVO getQuestionAt(Long sessionId, Integer position);

    /**
     * 题号面板：全量返回每个位置的作答状态。
     * <p>打开面板时请求一次即可，不校验会话状态。
     *
     * @param sessionId 会话 id
     * @return 总题数与题号列表
     */
    QuizItemsVO getSessionItems(Long sessionId);

    /**
     * 结果页：本次会话的成绩统计。
     * <p>不校验会话状态，进行中与已结束都能查看。
     *
     * @param sessionId 会话 id
     * @return 结果页数据
     */
    QuizResultVO getSessionResult(Long sessionId);

    /**
     * 结束本次刷题。
     * <p>幂等：已结束的会话再次调用直接返回成功，不报错。
     *
     * @param sessionId 会话 id
     */
    void finishSession(Long sessionId);

    /**
     * 全部重做：结束该用户原有进行中会话，按题库全部题目新建一局。
     * <p>旧会话的答题流水保留，不删除。
     *
     * @param libraryId 题库 id
     * @param orderMode SEQUENTIAL / RANDOM，不传默认顺序
     * @return 新会话与第一题
     */
    QuizSessionVO redoAll(Long libraryId, String orderMode);

    /**
     * 重做错题。
     * <p>带 sessionId 取「本会话答错且仍在错题库」；不带取「该题库当前错题库」。
     *
     * @param libraryId 题库 id
     * @param sessionId 来源会话 id，可空
     * @param orderMode SEQUENTIAL / RANDOM，不传默认顺序
     * @return 新会话与第一题
     */
    QuizSessionVO redoWrong(Long libraryId, Long sessionId, String orderMode);
}
