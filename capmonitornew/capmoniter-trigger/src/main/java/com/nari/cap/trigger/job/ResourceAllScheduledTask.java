package com.nari.cap.trigger.job;

import com.nari.cap.domain.job.service.MetricsCollectService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

// 4. 业务与模型基础信息任务
@Component
public class ResourceAllScheduledTask {
    @Resource
    private MetricsCollectService metricsCollectService;

    @Value("${capmonitor.testData:true}")
    private boolean isTestData;


    //ai_card_power_utilization、ai_card_time_power_utilization、ai_card_memory_utilization、cpu_utilization、memory_utilization
    @Scheduled(cron = "0 0/10 * * * ?") // 每1小时执行
    public void collectModelAndBusinessInfo() {
        if (isTestData) {
            metricsCollectService.mockAllProvincesRealMetrics();
            metricsCollectService.mockBaseInfoMetrics();

        }
    }
}
