package com.qimo.service;

/** 后台导入任务入口，执行前按任务 ID 原子领取 PENDING。 */
public interface ImportTaskWorker {

    void run(Long taskId);
}
