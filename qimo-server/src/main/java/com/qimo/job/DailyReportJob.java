package com.qimo.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 每日汇总任务（NFR-OBS-02）。
 * <p>每天 23:00 汇总：注册数、上传数、失败率、DB 行数、磁盘与 OSS 占用，发邮件给自己。
 */
@Component
public class DailyReportJob {

    /** 每日 23:00 执行 */
    @Scheduled(cron = "0 0 23 * * ?")
    public void report() {
        // TODO NFR-OBS-02：汇总指标并通过 MailSender 发送
    }
}
