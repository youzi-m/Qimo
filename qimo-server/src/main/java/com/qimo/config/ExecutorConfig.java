package com.qimo.config;

import com.qimo.properties.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 导入解析线程池。
 * <p>核心 1 / 最大 1 / 队列 10 / 满了直接拒绝（《02-架构设计》4.1、CAP-04）。
 */
@Configuration
@RequiredArgsConstructor
public class ExecutorConfig {

    private final AppProperties appProperties;

    @Bean("importExecutor")
    public ThreadPoolExecutor importExecutor() {
        AppProperties.ImportPool pool = appProperties.getImportPool();
        AtomicInteger index = new AtomicInteger(1);
        return new ThreadPoolExecutor(
                pool.getCorePoolSize(),
                pool.getMaxPoolSize(),
                pool.getKeepAliveSeconds(),
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(pool.getQueueCapacity()),
                r -> {
                    Thread thread = new Thread(r);
                    thread.setName("import-worker-" + index.getAndIncrement());
                    return thread;
                },
                new ThreadPoolExecutor.AbortPolicy()
        );
    }
}
