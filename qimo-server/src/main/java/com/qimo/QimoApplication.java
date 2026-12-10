package com.qimo;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Qimo 后端启动类。
 * 模块化单体，单进程部署。
 */
@SpringBootApplication
@MapperScan("com.qimo.mapper")
@EnableScheduling
public class QimoApplication {

    public static void main(String[] args) {
        SpringApplication.run(QimoApplication.class, args);
    }
}
