package com.nari.cap.trigger.job;

import com.nari.cap.domain.job.service.MetricsCollectService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

// 2. 算力与资源总量任务
@Component
public class ResourceTotalScheduledTask {
    @Resource
    private MetricsCollectService metricsCollectService;

    //model_total、model_business_app
    @Scheduled(cron = "0 */15 * * * ?") // 每15分钟执行
    public void collectResourceTotal() {
        metricsCollectService.collectResourceTotalMetrics();
    }
}
