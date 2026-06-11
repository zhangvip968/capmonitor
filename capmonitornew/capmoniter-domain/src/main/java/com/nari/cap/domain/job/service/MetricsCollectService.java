package com.nari.cap.domain.job.service;


import com.alibaba.fastjson.JSONObject;
import com.nari.cap.domain.job.model.entity.VmMetric;
import com.nari.cap.domain.metric.model.entity.PromRegion;
import com.nari.cap.domain.metric.service.PromRegionService;
import com.nari.cap.domain.prometheus.adapter.repository.IPrometheusRepository;
import com.nari.cap.domain.prometheus.adapter.repository.IVmAgentSender;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;

@Service
@Slf4j
public class MetricsCollectService {

    // 复用项目已有的 Prometheus 查询仓储
    @Resource
    private IPrometheusRepository prometheusRepository;

    @Resource
    private IVmAgentSender vmAgentSender;

    @Resource
    @Qualifier("metricCollectPool")
    private ExecutorService collectPool;

    @Resource
    private PromRegionService promRegionService;

    // 统一时间戳，同批次指标使用同一时间
    private long getCurrentTs() {
        return System.currentTimeMillis();
    }

    // ===================== 1. 实时利用率 1min =====================
    public void collectRealtimeUtilizationMetrics() {
        List<CompletableFuture<VmMetric>> futureList = new ArrayList<>();
        long ts = getCurrentTs();

        futureList.add(asyncQueryAndBuild("ai_card_power_utilization",
                "avg(src_ai_card_power) by (province, type)", ts));
        futureList.add(asyncQueryAndBuild("ai_card_time_power_utilization",
                "avg(src_ai_card_time_power) by (province, work)", ts));
        futureList.add(asyncQueryAndBuild("ai_card_memory_utilization",
                "avg(src_ai_card_memory) by (province, type)", ts));
        futureList.add(asyncQueryAndBuild("cpu_utilization",
                "avg(src_cpu_usage) by (province, type)", ts));
        futureList.add(asyncQueryAndBuild("memory_utilization",
                "avg(src_memory_usage) by (province, type)", ts));

        batchHandle(futureList);
    }

    // ===================== 2. 资源总量 15min =====================
    public void collectResourceTotalMetrics() {
        List<CompletableFuture<VmMetric>> futureList = new ArrayList<>();
        long ts = getCurrentTs();

        futureList.add(asyncQueryAndBuild("computing_power_total",
                "sum(src_computing_power_total) by (province)", ts));
        futureList.add(asyncQueryAndBuild("computing_power_allocated_total",
                "sum(src_computing_power_allocated) by (province)", ts));
        futureList.add(asyncQueryAndBuild("server_total",
                "sum(src_server_count) by (province, chip_type, status)", ts));
        futureList.add(asyncQueryAndBuild("ai_card_total",
                "sum(src_ai_card_count) by (province, chip_type, chip_model, status)", ts));

        batchHandle(futureList);
    }

    // ===================== 3. 模型调用 5min =====================
    public void collectModelInvocationMetrics() {
        List<CompletableFuture<VmMetric>> futureList = new ArrayList<>();
        long ts = getCurrentTs();

        futureList.add(asyncQueryAndBuild("model_invocation_total",
                "sum(src_model_invoke_total) by (province)", ts));
        futureList.add(asyncQueryAndBuild("model_invocation_failed_total",
                "sum(src_model_invoke_failed) by (province)", ts));
        futureList.add(asyncQueryAndBuild("model_input_token_total",
                "sum(src_model_input_token) by (province)", ts));
        futureList.add(asyncQueryAndBuild("model_output_token_total",
                "sum(src_model_output_token) by (province)", ts));
        futureList.add(asyncQueryAndBuild("model_prefix_cache_token_total",
                "sum(src_model_prefix_cache_token) by (province)", ts));

        batchHandle(futureList);
    }

    // ===================== 4. 基础元数据 1h =====================
    public void collectBaseInfoMetrics() {
        List<CompletableFuture<VmMetric>> futureList = new ArrayList<>();
        long ts = getCurrentTs();

        futureList.add(asyncQueryAndBuild("model_total",
                "count(src_model_info) by (province, category, active)", ts));
        futureList.add(asyncQueryAndBuild("model_business_app",
                "sum(src_business_app_count) by (province)", ts));

        batchHandle(futureList);
    }

    // ===================== 通用异步执行：查询 + 解析 + 组装指标 =====================
    private CompletableFuture<VmMetric> asyncQueryAndBuild(String targetMetric, String promql, long timestamp) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // 1. 构造查询入参
                PrometheusQueryVO queryVO = new PrometheusQueryVO();
                queryVO.setQuery(promql);

                // 2. 调用已有仓储查询 Prometheus
                PrometheusResultVO resultVO = prometheusRepository.query(queryVO);
                if (resultVO == null || CollectionUtils.isEmpty(resultVO.getResult())) {
                    log.warn("指标[{}]无查询数据, promql:{}", targetMetric, promql);
                    return null;
                }

                // 3. 解析第一条结果（多维度多条可自行遍历全部）
                Map<String, Object> dataRow = resultVO.getResult().get(0);
                JSONObject metricJson = (JSONObject) dataRow.get("metric");
                Object[] valueArr = (Object[]) dataRow.get("value");

                // 4. 解析标签
                Map<String, String> labels = new HashMap<>();
                if (metricJson != null) {
                    metricJson.forEach((k, v) -> labels.put(k, String.valueOf(v)));
                }

                // 5. 解析数值
                double val = 0D;
                if (valueArr != null && valueArr.length >= 2) {
                    val = Double.parseDouble(String.valueOf(valueArr[1]));
                }

                // 6. 组装推送指标
                VmMetric metric = new VmMetric();
                metric.setName(targetMetric);
                metric.setLabels(labels);
                metric.setValue(val);
                metric.setTimestamp(timestamp);
                return metric;

            } catch (Exception e) {
                log.error("指标[{}]查询组装异常 promql:{}", targetMetric, promql, e);
                return null;
            }
        }, collectPool);
    }

    // ===================== 统一等待任务 + 过滤空 + 批量推送 =====================
    private void batchHandle(List<CompletableFuture<VmMetric>> futureList) {
        CompletableFuture.allOf(futureList.toArray(new CompletableFuture[0]))
                .thenApply(v -> futureList.stream()
                        .map(CompletableFuture::join)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList()))
                .thenAccept(vmAgentSender::batchPush)
                .join();
    }
}
