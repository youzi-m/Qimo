package com.qimo.support;

import com.qimo.service.ImportTaskWorker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;

/** 投递已经提交的导入任务。 */
@Slf4j
@Component
public class ImportTaskDispatcher {

//    @Autowired
//    @Qualifier("importTaskExecutor")
//    private TaskExecutor importTaskExecutor;
//
//    @Autowired
//    private ImportTaskWorker worker;
//
//    /** 投递失败时保留 PENDING，供扫描器补投。 */
//    public void trySubmit(Long taskId) {
//        try {
//            importTaskExecutor.execute(() -> worker.run(taskId));
//        } catch (RuntimeException ex) {
//            log.warn("任务投递失败，保留 PENDING，taskId={}", taskId, ex);
//        }
//    }
}
