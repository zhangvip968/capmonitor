//package com.nari.cap.trigger.job;
//
//import com.nari.cap.domain.job.service.MetricsCollectService;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.scheduling.annotation.Scheduled;
//import org.springframework.stereotype.Component;
//
//import javax.annotation.Resource;
//
//// 3. 模型调用统计任务
//@Component
//public class ModelInvocationScheduledTask {
//    @Resource
//    private MetricsCollectService metricsCollectService;
//    @Value("${capmonitor.env:false}")
//    private boolean isEnv;
//    //computing_power_total、computing_power_allocated_total、server_total、ai_card_total
//    @Scheduled(cron = "0 0 */1 * * ?") // 每1小时执行
//    public void collectInvocationMetrics() {
//        if (isEnv) {
//            metricsCollectService.collectModelInvocationMetrics();
//        }
//        else {
//            metricsCollectService.mockModelInvocationMetrics();
//        }
//    }
//}
