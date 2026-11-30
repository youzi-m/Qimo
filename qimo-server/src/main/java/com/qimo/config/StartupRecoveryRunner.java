package com.qimo.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动补偿：把残留的「进行中」导入任务改为失败（可重试）。
 * <p>对应《00-需求规格》6.5 BR-TASK 与 NFR-REL-02「服务重启无悬空任务」。
 */
@Component
public class StartupRecoveryRunner implements ApplicationRunner {

    @Override
    public void run(ApplicationArguments args) {
        // TODO 调用 UploadService.recoverOnStartup()
    }
}
