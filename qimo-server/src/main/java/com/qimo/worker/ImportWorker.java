package com.qimo.worker;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 解析任务执行体。
 * <p>后台执行分三段，避免长事务（《02-架构设计》4.1）：
 * <pre>
 * ① 短事务：把状态改为「进行中」
 * ② 事务外：解析文档（10–30 秒，绝不包在事务里）
 * ③ 短事务：一次写入题库、题目、任务状态
 * </pre>
 */
@Component
@RequiredArgsConstructor
public class ImportWorker {

    /**
     * 执行一个解析任务。
     *
     * @param taskId 任务 id
     */
    public void run(Long taskId) {
        // TODO ① markRunning → ② 取文件并 parse → ③ markSuccess / markFailed
    }
}
