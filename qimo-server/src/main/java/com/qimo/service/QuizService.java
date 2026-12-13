package com.qimo.service;

import com.qimo.pojo.vo.OrderSwitchVO;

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
}
