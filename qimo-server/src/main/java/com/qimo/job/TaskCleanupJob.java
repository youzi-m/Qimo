package com.qimo.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 清理任务。
 * <p>任务记录永久保留；对象存储上的 docx 源文件 24 小时后由生命周期规则删除（BR-TASK）。
 * <p>解析失败率 &gt; 20% 立即告警（NFR-OBS-03）。
 */
@Component
public class TaskCleanupJob {

    /** 每小时检查一次 */
    @Scheduled(cron = "0 0 * * * ?")
    public void cleanup() {
        // TODO NFR-OBS-03：统计失败率并在超阈值时告警
    }
}
