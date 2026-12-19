package com.qimo.service.user;

/** 后台导入任务入口，执行前按任务 ID 原子领取 PENDING。 */
public interface ImportTaskWorker {

    /** 执行导入任务。 */
     void run(Long taskId);
}
