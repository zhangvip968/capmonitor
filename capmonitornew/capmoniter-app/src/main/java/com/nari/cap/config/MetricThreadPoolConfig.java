package com.nari.cap.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.LinkedBlockingQueue;

@Configuration
public class MetricThreadPoolConfig {

    @Bean("metricCollectPool")
    public ExecutorService metricCollectPool() {
        return new ThreadPoolExecutor(
                8,
                16,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(200),
                r -> new Thread(r, "metric-collect-thread-"),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }
}
