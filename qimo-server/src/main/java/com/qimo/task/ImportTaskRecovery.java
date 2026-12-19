package com.qimo.task;

import com.qimo.common.constant.CodeEnum;
import com.qimo.mapper.user.ImportTaskMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 导入任务的兜底恢复。
 * <p>启动时把上个进程遗留的 RUNNING 置为失败，再补投 PENDING；
 * 运行期每 30 秒扫一次 PENDING，补投被线程池拒绝的任务。
 */
@Slf4j
@Component
public class ImportTaskRecovery implements ApplicationRunner {

    /** 每轮最多补投的任务数，与线程池排队容量一致 */
    private static final int SCAN_BATCH = 10;

    /** 扫描间隔，单位毫秒 */
    private static final long SCAN_INTERVAL_MS = 30_000L;

    @Autowired
    private ImportTaskMapper importTaskMapper;

    @Autowired
    private ImportTaskDispatcher importTaskDispatcher;

    /** 启动补偿：先清理上个进程遗留的 RUNNING，再补投 PENDING。 */
    @Override
    public void run(ApplicationArguments args) {
        try {
            int failed = importTaskMapper.failRunningTasks(
                    CodeEnum.SERVER_RESTART.getCode(),
                    CodeEnum.SERVER_RESTART.getMessage());
            if (failed > 0) {
                log.warn("启动补偿：{} 个 RUNNING 任务置为失败", failed);
            }
        } catch (Exception ex) {
            log.error("启动补偿清理 RUNNING 失败", ex);
        }
        scanPending();
    }

    /** 运行期兜底：把停留在 PENDING 的任务重新投进线程池。 */
    @Scheduled(fixedDelay = SCAN_INTERVAL_MS, initialDelay = SCAN_INTERVAL_MS)
    public void scanPending() {
        List<Long> ids;
        try {
            ids = importTaskMapper.selectPendingIds(SCAN_BATCH);
        } catch (Exception ex) {
            log.error("扫描 PENDING 任务失败", ex);
            return;
        }
        if (ids.isEmpty()) {
            return;
        }
        int submitted = 0;
        for (Long id : ids) {
            if (!importTaskDispatcher.trySubmit(id)) {
                log.warn("线程池已满，本轮补投中止：已投 {} 条，剩余下轮再投", submitted);
                return;
            }
            submitted++;
        }
        log.info("补投 PENDING 任务 {} 条", submitted);
    }
}
