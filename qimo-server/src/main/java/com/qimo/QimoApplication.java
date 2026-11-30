package com.qimo;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Qimo 后端启动类。
 * <p>模块化单体，单进程部署（《01-技术选型与决策》3.1.3）。
 */
@SpringBootApplication
@EnableScheduling
@MapperScan("com.qimo.mapper")
public class QimoApplication {

    public static void main(String[] args) {
        SpringApplication.run(QimoApplication.class, args);
    }
}
