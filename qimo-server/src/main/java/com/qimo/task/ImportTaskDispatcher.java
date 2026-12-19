package com.qimo.task;

import com.qimo.service.user.ImportTaskWorker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;

/** 投递已经提交的导入任务。 */
@Slf4j
@Component
public class ImportTaskDispatcher {

    @Autowired
    @Qualifier("importTaskExecutor")
    private TaskExecutor importTaskExecutor;

    @Autowired
    private ImportTaskWorker worker;

    /**
     * 投递任务。
     *
     * @param taskId 任务 id
     * @return 投递成功返回 true；队列已满返回 false，由调用方决定是否下轮再投
     */
    public boolean trySubmit(Long taskId) {
        try {
            importTaskExecutor.execute(() -> worker.run(taskId));
            return true;
        } catch (RuntimeException ex) {
            log.warn("任务投递失败，保留 PENDING，taskId={}，{}", taskId, ex.getClass().getSimpleName());
            return false;
        }
    }
}
