package com.qimo.service;

/** 题目业务。 */
public interface QuestionService {

    /**
     * 删除单题，级联清理答题记录、错题、修正日志与会话题目。
     * <p>该题存在于进行中的会话时拒绝删除；已结束会话不阻止。
     *
     * @param questionId 题目 id
     */
    void deleteQuestion(Long questionId);
}
