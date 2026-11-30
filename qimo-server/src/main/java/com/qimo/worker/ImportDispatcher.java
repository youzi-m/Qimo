package com.qimo.worker;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * 导入任务派发器。
 * <p>规则：**事务提交后再提交线程池**，顺序反了会偶发「任务一直待处理」（《02-架构设计》4.1）；
 * 队列满时任务置失败（A0503），提示「当前任务较多，请稍后再试」。
 */
@Component
@RequiredArgsConstructor
public class ImportDispatcher {

    private final ThreadPoolExecutor importExecutor;

    /**
     * 派发一个解析任务。
     *
     * @param taskId 任务 id
     */
    public void dispatch(Long taskId) {
        // TODO 在事务提交后调用：importExecutor.execute(() -> uploadService.parse(taskId))
        //      捕获 RejectedExecutionException → markFailed(taskId, A0503, QUEUE_FULL)
    }
}
