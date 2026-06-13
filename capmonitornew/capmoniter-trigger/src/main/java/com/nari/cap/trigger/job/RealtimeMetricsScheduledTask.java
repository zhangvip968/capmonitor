//package com.nari.cap.trigger.job;
//
//import com.nari.cap.domain.job.service.MetricsCollectService;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.scheduling.annotation.Scheduled;
//import org.springframework.stereotype.Component;
//
//import javax.annotation.Resource;
//
//@Component
//public class RealtimeMetricsScheduledTask {
//    @Resource
//    private MetricsCollectService metricsCollectService;
//
//    @Value("${capmonitor.env:false}")
//    private boolean isEnv;
//
//    //model_invocation_total、model_invocation_failed_total、model_input_token_total、model_output_token_total、model_prefix_cache_token_total
//    @Scheduled(cron = "0 0 */1 * * ?") // 每1小时执行
//    public void collectRealtimeMetrics() {
//        if (isEnv) {
//            metricsCollectService.collectRealtimeUtilizationMetrics();
//        }
//        else {
//            metricsCollectService.mockRealtimeUtilizationMetrics();
//        }
//    }
//}
