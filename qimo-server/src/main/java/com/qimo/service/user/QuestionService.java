package com.qimo.service.user;

/** 题目业务。 */
public interface QuestionService {

    /**
     * 删除单题，级联清理答题记录、错题、修正日志与会话题目。
     * <p>该题存在于进行中的会话时拒绝删除；已结束会话不阻止。
     *
     * @param questionId 题目 id
     */
    void deleteQuestion(Long questionId);

    /**
     * 修正标准答案，并重算该题的全部历史作答记录。
     * <p>只允许改答案，不改题干与选项；修正后同步错题库状态。
     *
     * @param questionId 题目 id
     * @param newAnswer  修正后的答案，格式同入库约定
     */
    void fixAnswer(Long questionId, String newAnswer);
}
