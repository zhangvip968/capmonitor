//package com.nari.cap.trigger.job;
//
//import com.nari.cap.domain.job.service.MetricsCollectService;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.scheduling.annotation.Scheduled;
//import org.springframework.stereotype.Component;
//
//import javax.annotation.Resource;
//
//// 2. 算力与资源总量任务
//@Component
//public class ResourceTotalScheduledTask {
//    @Resource
//    private MetricsCollectService metricsCollectService;
//    @Value("${capmonitor.env:false}")
//    private boolean isEnv;
//
//    //model_total、model_business_app
//    @Scheduled(cron = "0 0 */1 * * ?") // 每1小时执行
//    public void collectResourceTotal() {
//        if (isEnv) {
//            metricsCollectService.collectResourceTotalMetrics();
//        }
//        else {
//            metricsCollectService.mockResourceTotalMetrics();
//        }
//    }
//}
