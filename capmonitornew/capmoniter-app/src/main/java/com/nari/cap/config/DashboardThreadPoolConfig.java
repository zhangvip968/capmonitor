package com.nari.cap.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * 仪表盘专用线程池配置
 * <p>
 * 为 DashboardServiceImpl 提供独立线程池，
 * 避免与指标采集线程池 (metricCollectPool) 互相影响。
 * <p>
 * 核心线程数设为5，对应5个指标枚举的并行查询；
 * 最大线程数设为10，可同时覆盖全网/省市两个页面的并行查询。
 */
@Configuration
public class DashboardThreadPoolConfig {

    @Bean("dashboardQueryPool")
    public ExecutorService dashboardQueryPool() {
        return new ThreadPoolExecutor(
                5,
                10,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(100),
                r -> new Thread(r, "dashboard-query-thread-"),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }
}
