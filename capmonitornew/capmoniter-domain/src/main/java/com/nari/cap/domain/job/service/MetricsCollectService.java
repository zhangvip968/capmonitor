package com.nari.cap.domain.job.service;


import com.alibaba.fastjson.JSONObject;
import com.nari.cap.domain.job.model.entity.VmMetric;
import com.nari.cap.domain.metric.model.entity.PromRegion;
import com.nari.cap.domain.metric.service.PromRegionService;
import com.nari.cap.domain.prometheus.adapter.repository.IPrometheusRepository;
import com.nari.cap.domain.prometheus.adapter.repository.IVictoriaMetricsRepository;
import com.nari.cap.domain.prometheus.adapter.repository.IVmAgentSender;
import com.nari.cap.domain.prometheus.model.entity.PromMetricLibEntity;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;
import com.nari.cap.domain.prometheus.service.PrometheusService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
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

    @Resource
    private PrometheusService prometheusService;

    @Resource
    private IVictoriaMetricsRepository victoriaMetricsRepository;

    // 统一时间戳，同批次指标使用同一时间
    private long getCurrentTs() {
        return System.currentTimeMillis();
    }

    // ===================== 1. 实时利用率 1min =====================
    public void collectRealtimeUtilizationMetrics() {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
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

//        batchHandle(futureList);
    }

    // ===================== 2. 资源总量 15min =====================
    public void collectResourceTotalMetrics() {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
        long ts = getCurrentTs();

        futureList.add(asyncQueryAndBuild("computing_power_total",
                "sum(src_computing_power_total) by (province)", ts));
        futureList.add(asyncQueryAndBuild("computing_power_allocated_total",
                "sum(src_computing_power_allocated) by (province)", ts));
        futureList.add(asyncQueryAndBuild("server_total",
                "sum(src_server_count) by (province, chip_type, status)", ts));
        futureList.add(asyncQueryAndBuild("ai_card_total",
                "sum(src_ai_card_count) by (province, chip_type, chip_model, status)", ts));

//        batchHandle(futureList);
    }

    // ===================== 3. 模型调用 5min =====================
    public void collectModelInvocationMetrics() {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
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

//        batchHandle(futureList);
    }

    // ===================== 4. 基础元数据 1h =====================
    public void collectBaseInfoMetrics() {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
        long ts = getCurrentTs();

        futureList.add(asyncQueryAndBuild("model_total",
                "count(src_model_info) by (province, category, active)", ts));
        futureList.add(asyncQueryAndBuild("model_business_app",
                "sum(src_business_app_count) by (province)", ts));

//        batchHandle(futureList);
    }

    // ===================== 通用异步执行：查询 + 解析 + 组装指标 =====================
    private CompletableFuture<Map<String, Object>> asyncQueryAndBuild(String targetMetric, String promql, long timestamp) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // 1. 构造查询入参
                PromMetricLibEntity queryVO = PromMetricLibEntity.builder().promql(promql)
                        .build();
                return prometheusService.queryAndPushMetric(queryVO, null, null, null, null);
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

    // ===================== 通用异步执行：生成模拟数据 + 转换 + 推送 =====================

    /**
     * 快速创建标签Map
     *
     * @param kvs 键值对，格式为 key1, value1, key2, value2...
     * @return 标签Map
     */
    private Map<String, String> createLabels(String... kvs) {
        Map<String, String> map = new HashMap<>();
        for (int i = 0; i < kvs.length; i += 2) {
            map.put(kvs[i], kvs[i + 1]);
        }
        return map;
    }

    /**
     * 异步生成模拟数据并推送到VictoriaMetrics
     * <p>
     * 完整流程：
     * <ol>
     *   <li>根据标签组合和基准值生成模拟时序数据（metric + values + timestamps）</li>
     *   <li>构造 PrometheusResultVO 并转换为 VictoriaMetrics JSON行格式</li>
     *   <li>调用 victoriaMetricsRepository.pushJsonData() 推送数据</li>
     * </ol>
     *
     * @param targetMetric      指标名称
     * @param labelCombinations 标签组合列表
     * @param baseValue         基准数值
     * @param variance          波动范围
     * @param pointCount        数据点数量
     * @param intervalMs        数据点间隔（毫秒）
     * @return CompletableFuture&lt;Map&lt;String, Object&gt;&gt;，包含 data（PrometheusResultVO）和 pushSuccess
     */
    private CompletableFuture<Map<String, Object>> asyncMockAndBuild(String targetMetric,
                                                                     List<Map<String, String>> labelCombinations,
                                                                     double baseValue, double variance,
                                                                     int pointCount, long intervalMs) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                List<Map<String, Object>> resultList = new ArrayList<>();
                long now = System.currentTimeMillis();

                for (Map<String, String> baseLabels : labelCombinations) {
                    Map<String, Object> metricItem = new HashMap<>();

                    // 构造 metric 标签集，包含 __name__
                    Map<String, Object> metricMap = new HashMap<>(baseLabels);
                    metricMap.put("__name__", targetMetric);
                    metricItem.put("metric", metricMap);

                    // 生成 values 和 timestamps 数组
                    double[] values = new double[pointCount];
                    long[] timestamps = new long[pointCount];

                    for (int i = 0; i < pointCount; i++) {
                        // 数值变化：随机波动 + 正弦趋势，确保每个点数值不同
                        double randomFactor = Math.random() * 2 - 1;
                        double trendFactor = Math.sin(i * 0.7 + Math.random()) * 0.15;
                        double value = baseValue + variance * randomFactor + baseValue * trendFactor;
                        values[i] = Math.max(0, Math.round(value * 100.0) / 100.0);
                        timestamps[i] = now - (pointCount - 1 - i) * intervalMs;
                    }

                    metricItem.put("values", values);
                    metricItem.put("timestamps", timestamps);
                    resultList.add(metricItem);
                }

                // 构造 PrometheusResultVO
                PrometheusResultVO resultVO = new PrometheusResultVO();
                resultVO.setStatus("success");
                resultVO.setResultType("matrix");
                resultVO.setResult(resultList);

                // 转换为 VictoriaMetrics JSON行格式并推送
                String jsonLines = prometheusService.convertToVictoriaMetricsJson(resultVO);
                boolean pushSuccess = false;
                if (jsonLines != null && !jsonLines.trim().isEmpty()) {
                    log.info("推送模拟指标到VictoriaMetrics, metric={}, seriesCount={}", targetMetric, resultList.size());
                    pushSuccess = victoriaMetricsRepository.pushJsonData(jsonLines);
                }

                Map<String, Object> result = new HashMap<>();
                result.put("data", resultVO);
                result.put("pushSuccess", pushSuccess);
                return result;

            } catch (Exception e) {
                log.error("指标[{}]模拟数据生成推送异常", targetMetric, e);
                return null;
            }
        }, collectPool);
    }

    // ===================== 1. 实时利用率模拟数据 1min =====================

    /**
     * 生成实时利用率指标的模拟数据（province=1 全网，province=320000 江苏省）
     */
    public void mockRealtimeUtilizationMetrics() {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
        long intervalMs = 60 * 1000L; // 1分钟间隔

        // ai_card_power_utilization
        futureList.add(asyncMockAndBuild("ai_card_power_utilization",
                Arrays.asList(
                        createLabels("province", "1", "type", "avg"),
                        createLabels("province", "320000", "type", "avg")
                ), 65.5, 5.0, 1, intervalMs));
        // ai_card_time_power_utilization
        futureList.add(asyncMockAndBuild("ai_card_time_power_utilization",
                Arrays.asList(
                        createLabels("province", "1", "work", "on"),
                        createLabels("province", "320000", "work", "on")
                ), 70.2, 5.0, 1, intervalMs));
        // ai_card_memory_utilization
        futureList.add(asyncMockAndBuild("ai_card_memory_utilization",
                Arrays.asList(
                        createLabels("province", "1", "type", "avg"),
                        createLabels("province", "320000", "type", "avg")
                ), 60.8, 5.0, 1, intervalMs));
        // cpu_utilization
        futureList.add(asyncMockAndBuild("cpu_utilization",
                Arrays.asList(
                        createLabels("province", "1", "type", "avg"),
                        createLabels("province", "320000", "type", "avg")
                ), 55.3, 5.0, 1, intervalMs));
        // memory_utilization
        futureList.add(asyncMockAndBuild("memory_utilization",
                Arrays.asList(
                        createLabels("province", "1", "type", "avg"),
                        createLabels("province", "320000", "type", "avg")
                ), 58.7, 5.0, 1, intervalMs));

        // 等待所有异步任务完成
        CompletableFuture.allOf(futureList.toArray(new CompletableFuture[0])).join();
    }

    // ===================== 2. 资源总量模拟数据 15min =====================

    /**
     * 生成资源总量指标的模拟数据（15个数据点，province=1 全网，province=320000 江苏省）
     */
    public void mockResourceTotalMetrics() {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
        long intervalMs = 60 * 1000L; // 1分钟间隔，共15个点覆盖15分钟

        // computing_power_total
        futureList.add(asyncMockAndBuild("computing_power_total",
                Arrays.asList(
                        createLabels("province", "1"),
                        createLabels("province", "320000")
                ), 2.5E10, 1.0E9, 15, intervalMs));
        // computing_power_allocated_total
        futureList.add(asyncMockAndBuild("computing_power_allocated_total",
                Arrays.asList(
                        createLabels("province", "1"),
                        createLabels("province", "320000")
                ), 2.0E10, 8.0E8, 15, intervalMs));
        // server_total - 全网
        futureList.add(asyncMockAndBuild("server_total",
                Arrays.asList(
                        createLabels("province", "1", "chip_type", "npu", "status", "operational"),
                        createLabels("province", "1", "chip_type", "nvidia", "status", "operational"),
                        createLabels("province", "1", "chip_type", "npu", "status", "monitoring")
                ), 300, 30, 15, intervalMs));
        // server_total - 江苏省
        futureList.add(asyncMockAndBuild("server_total",
                Arrays.asList(
                        createLabels("province", "320000", "chip_type", "npu", "status", "operational"),
                        createLabels("province", "320000", "chip_type", "nvidia", "status", "operational"),
                        createLabels("province", "320000", "chip_type", "npu", "status", "monitoring")
                ), 60, 6, 15, intervalMs));
        // ai_card_total - 全网
        futureList.add(asyncMockAndBuild("ai_card_total",
                Arrays.asList(
                        createLabels("province", "1", "chip_type", "npu", "chip_model", "910B", "status", "operational"),
                        createLabels("province", "1", "chip_type", "nvidia", "chip_model", "A100", "status", "operational"),
                        createLabels("province", "1", "chip_type", "npu", "chip_model", "910C", "status", "operational")
                ), 1000, 100, 15, intervalMs));
        // ai_card_total - 江苏省
        futureList.add(asyncMockAndBuild("ai_card_total",
                Arrays.asList(
                        createLabels("province", "320000", "chip_type", "npu", "chip_model", "910B", "status", "operational"),
                        createLabels("province", "320000", "chip_type", "nvidia", "chip_model", "A100", "status", "operational")
                ), 200, 20, 15, intervalMs));

        // 等待所有异步任务完成
        CompletableFuture.allOf(futureList.toArray(new CompletableFuture[0])).join();
    }

    // ===================== 3. 模型调用模拟数据 5min =====================

    /**
     * 生成模型调用指标的模拟数据（5个数据点，province=1 全网，province=320000 江苏省）
     */
    public void mockModelInvocationMetrics() {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
        long intervalMs = 60 * 1000L; // 1分钟间隔，共5个点覆盖5分钟

        // model_invocation_total
        futureList.add(asyncMockAndBuild("model_invocation_total",
                Arrays.asList(
                        createLabels("province", "1"),
                        createLabels("province", "320000")
                ), 100000, 10000, 5, intervalMs));
        // model_invocation_failed_total
        futureList.add(asyncMockAndBuild("model_invocation_failed_total",
                Arrays.asList(
                        createLabels("province", "1"),
                        createLabels("province", "320000")
                ), 500, 50, 5, intervalMs));
        // model_input_token_total
        futureList.add(asyncMockAndBuild("model_input_token_total",
                Arrays.asList(
                        createLabels("province", "1"),
                        createLabels("province", "320000")
                ), 5.0E7, 5.0E6, 5, intervalMs));
        // model_output_token_total
        futureList.add(asyncMockAndBuild("model_output_token_total",
                Arrays.asList(
                        createLabels("province", "1"),
                        createLabels("province", "320000")
                ), 3.0E7, 3.0E6, 5, intervalMs));
        // model_prefix_cache_token_total
        futureList.add(asyncMockAndBuild("model_prefix_cache_token_total",
                Arrays.asList(
                        createLabels("province", "1"),
                        createLabels("province", "320000")
                ), 5.0E6, 5.0E5, 5, intervalMs));

        // 等待所有异步任务完成
        CompletableFuture.allOf(futureList.toArray(new CompletableFuture[0])).join();
    }

    // ===================== 4. 基础元数据模拟数据 1h =====================

    /**
     * 生成基础元数据指标的模拟数据（province=1 全网，province=320000 江苏省）
     */
    public void mockBaseInfoMetrics() {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
        long intervalMs = 60 * 1000L; // 1分钟间隔

        // model_total - 全网
        futureList.add(asyncMockAndBuild("model_total",
                Arrays.asList(
                        createLabels("province", "1", "category", "semantic", "active", "true"),
                        createLabels("province", "1", "category", "multimodal", "active", "true"),
                        createLabels("province", "1", "category", "visual", "active", "false")
                ), 25, 2, 1, intervalMs));
        // model_total - 江苏省
        futureList.add(asyncMockAndBuild("model_total",
                Arrays.asList(
                        createLabels("province", "320000", "category", "semantic", "active", "true"),
                        createLabels("province", "320000", "category", "multimodal", "active", "true")
                ), 5, 1, 1, intervalMs));
        // model_business_app - 全网
        futureList.add(asyncMockAndBuild("model_business_app",
                Arrays.asList(
                        createLabels("province", "1")
                ), 30, 3, 1, intervalMs));
        // model_business_app - 江苏省
        futureList.add(asyncMockAndBuild("model_business_app",
                Arrays.asList(
                        createLabels("province", "320000")
                ), 6, 1, 1, intervalMs));

        // 等待所有异步任务完成
        CompletableFuture.allOf(futureList.toArray(new CompletableFuture[0])).join();
    }
}
