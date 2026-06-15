package com.nari.cap.domain.job.service;


import com.nari.cap.domain.job.model.entity.VmMetric;
import com.nari.cap.domain.metric.service.PromRegionService;
import com.nari.cap.domain.prometheus.PrometheusRemoteWriterService;
import com.nari.cap.domain.prometheus.adapter.repository.IPrometheusRepository;
import com.nari.cap.domain.prometheus.adapter.repository.IVictoriaMetricsRepository;
import com.nari.cap.domain.prometheus.adapter.repository.IVmAgentSender;
import com.nari.cap.domain.prometheus.model.entity.PromMetricLibEntity;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;
import com.nari.cap.domain.prometheus.service.PrometheusService;
import lombok.extern.slf4j.Slf4j;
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

    @Resource
    private PrometheusService prometheusService;

    @Resource
    private IVictoriaMetricsRepository victoriaMetricsRepository;

    @Resource
    private PrometheusRemoteWriterService prometheusRemoteWriterService;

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
     * 生成模拟指标数据（纯数据生成，不推送）
     * <p>
     * 核心复用方法：供 VictoriaMetrics 推送和 Prometheus Remote Write 推送共用，
     * 只负责构建 PrometheusResultVO，不关心推送目标。
     *
     * @param targetMetric      指标名称
     * @param labelCombinations 标签组合列表
     * @param baseValue         基准数值
     * @param variance          波动范围（0=原值模式，>0=波动模式）
     * @param pointCount        数据点数量
     * @param intervalMs        数据点间隔（毫秒）
     * @return 包含 metric/values/timestamps 的 PrometheusResultVO
     */
    private PrometheusResultVO buildMockResultVO(String targetMetric,
                                                  List<Map<String, String>> labelCombinations,
                                                  double baseValue, double variance,
                                                  int pointCount, long intervalMs) {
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
                double value;
                if (variance == 0) {
                    value = baseValue;
                } else {
                    double randomFactor = Math.random() * 2 - 1;
                    double trendFactor = Math.sin(i * 0.7 + Math.random()) * 0.15;
                    value = baseValue + variance * randomFactor + baseValue * trendFactor;
                }
                values[i] = Math.max(0, Math.round(value * 100.0) / 100.0);
                timestamps[i] = now - (pointCount - 1 - i) * intervalMs;
            }
            metricItem.put("values", values);
            metricItem.put("timestamps", timestamps);
            resultList.add(metricItem);
        }

        PrometheusResultVO resultVO = new PrometheusResultVO();
        resultVO.setStatus("success");
        resultVO.setResultType("matrix");
        resultVO.setResult(resultList);
        return resultVO;
    }

    /**
     * 异步生成模拟数据并推送到VictoriaMetrics
     * <p>
     * 复用 {@link #buildMockResultVO} 生成数据，推送到 VictoriaMetrics JSON行格式端点。
     */
    private CompletableFuture<Map<String, Object>> asyncMockAndBuild(String targetMetric,
                                                                     List<Map<String, String>> labelCombinations,
                                                                     double baseValue, double variance,
                                                                     int pointCount, long intervalMs) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // 复用公共数据生成方法
                PrometheusResultVO resultVO = buildMockResultVO(targetMetric, labelCombinations, baseValue, variance, pointCount, intervalMs);

                // 转换为 VictoriaMetrics JSON行格式并推送
                String jsonLines = prometheusService.convertToVictoriaMetricsJson(resultVO);
                boolean pushSuccess = false;
                if (jsonLines != null && !jsonLines.trim().isEmpty()) {
                    log.info("推送模拟指标到VictoriaMetrics, metric={}, seriesCount={}", targetMetric, resultVO.getResult().size());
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

    /**
     * 异步生成模拟数据并通过 Prometheus Remote Write 协议推送到指定 Prometheus 实例
     * <p>
     * 复用 {@link #buildMockResultVO} 生成数据，与 {@link #asyncMockAndBuild} 区别仅在于推送协议。
     *
     * @param prometheusUrl Prometheus 实例地址（如 http://10.149.157.101:9090）
     */
    private CompletableFuture<Map<String, Object>> asyncMockAndPushToPrometheus(
            String targetMetric, List<Map<String, String>> labelCombinations,
            double baseValue, double variance, int pointCount, long intervalMs,
            String prometheusUrl) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // 复用公共数据生成方法
                PrometheusResultVO resultVO = buildMockResultVO(targetMetric, labelCombinations, baseValue, variance, pointCount, intervalMs);

                // 通过 Prometheus Remote Write 协议推送
                log.info("推送模拟指标到Prometheus, metric={}, seriesCount={}, url={}", targetMetric, resultVO.getResult().size(), prometheusUrl);
                prometheusRemoteWriterService.remoteWrite(targetMetric, resultVO, prometheusUrl);

                Map<String, Object> result = new HashMap<>();
                result.put("data", resultVO);
                result.put("pushSuccess", true);
                return result;
            } catch (Exception e) {
                log.error("指标[{}]模拟数据推送到Prometheus异常, url={}", targetMetric, prometheusUrl, e);
                return null;
            }
        }, collectPool);
    }

    // ===================== 1. 实时利用率模拟数据 1min =====================

    /**
     * 生成实时利用率指标的模拟数据（基于测试数据文档，覆盖全量网省+总部+直属单位）
     * <p>
     * 5项指标：ai_card_power_utilization, ai_card_time_power_utilization,
     *         ai_card_memory_utilization, cpu_utilization, memory_utilization
     */
    public void mockRealtimeUtilizationMetrics() {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
        long intervalMs = 60 * 1000L;

        for (Object[] row : PROVINCE_FULL_DATA) {
            String prov = (String) row[0];
            double avgUtil = ((Number) row[5]).doubleValue();
            double maxUtil = ((Number) row[6]).doubleValue();
            double memUtil = ((Number) row[7]).doubleValue();
            double workOn  = ((Number) row[8]).doubleValue();
            double workOff = ((Number) row[9]).doubleValue();

            // ai_card_power_utilization: type=avg + type=max
            futureList.add(asyncMockAndBuild("ai_card_power_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "avg")),
                    avgUtil, avgUtil * 0.05, 1, intervalMs));
            futureList.add(asyncMockAndBuild("ai_card_power_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "max")),
                    maxUtil, maxUtil * 0.05, 1, intervalMs));

            // ai_card_time_power_utilization: work=on + work=off
            futureList.add(asyncMockAndBuild("ai_card_time_power_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "work", "on")),
                    workOn, workOn * 0.05, 1, intervalMs));
            futureList.add(asyncMockAndBuild("ai_card_time_power_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "work", "off")),
                    workOff, workOff * 0.05, 1, intervalMs));

            // ai_card_memory_utilization: type=avg
            futureList.add(asyncMockAndBuild("ai_card_memory_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "avg")),
                    memUtil, memUtil * 0.05, 1, intervalMs));

            // cpu_utilization: type=avg + type=max（按算力利用率的60%近似）
            double cpuAvg = avgUtil * 0.6;
            double cpuMax = maxUtil * 0.6;
            futureList.add(asyncMockAndBuild("cpu_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "avg")),
                    cpuAvg, cpuAvg * 0.05, 1, intervalMs));
            futureList.add(asyncMockAndBuild("cpu_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "max")),
                    cpuMax, cpuMax * 0.05, 1, intervalMs));

            // memory_utilization: type=avg + type=max（按显存利用率的1.5/2倍近似）
            double memAvg = memUtil * 1.5;
            double memMax = memUtil * 2.0;
            futureList.add(asyncMockAndBuild("memory_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "avg")),
                    memAvg, memAvg * 0.05, 1, intervalMs));
            futureList.add(asyncMockAndBuild("memory_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "max")),
                    memMax, memMax * 0.05, 1, intervalMs));
        }

        log.info("mockRealtimeUtilizationMetrics 推送实时利用率指标, 覆盖{}个区域", PROVINCE_FULL_DATA.length);
        CompletableFuture.allOf(futureList.toArray(new CompletableFuture[0])).join();
    }

    // ===================== 2. 资源总量模拟数据 15min =====================

    /**
     * 生成资源总量指标的模拟数据（基于测试数据文档，覆盖全量网省+总部+直属单位）
     * <p>
     * 4项指标：computing_power_total, computing_power_allocated_total, server_total, ai_card_total
     */
    public void mockResourceTotalMetrics() {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
        long intervalMs = 60 * 1000L;

        for (Object[] row : PROVINCE_FULL_DATA) {
            String prov = (String) row[0];
            double totalPflops = ((Number) row[1]).doubleValue();
            int totalServers = ((Number) row[2]).intValue();
            int totalCards = ((Number) row[3]).intValue();
            int opServers = ((Number) row[4]).intValue();
            double avgUtil = ((Number) row[5]).doubleValue();
            int nonOpServers = totalServers - opServers;

            // computing_power_total
            futureList.add(asyncMockAndBuild("computing_power_total",
                    java.util.Collections.singletonList(createLabels("province", prov)),
                    totalPflops, totalPflops * 0.01, 1, intervalMs));

            // computing_power_allocated_total = 总算力 × 算力利用率 / 100
            double allocatedPflops = totalPflops * avgUtil / 100.0;
            futureList.add(asyncMockAndBuild("computing_power_allocated_total",
                    java.util.Collections.singletonList(createLabels("province", prov)),
                    allocatedPflops, allocatedPflops * 0.01, 1, intervalMs));

            // server_total: npu在运 + nvidia在运 + 未投运
            int npuOpServers = (int) (opServers * 0.8);
            int nvidiaOpServers = opServers - npuOpServers;
            futureList.add(asyncMockAndBuild("server_total",
                    java.util.Collections.singletonList(createLabels("province", prov, "chip_type", "npu", "status", "operational")),
                    npuOpServers, npuOpServers * 0.05, 1, intervalMs));
            futureList.add(asyncMockAndBuild("server_total",
                    java.util.Collections.singletonList(createLabels("province", prov, "chip_type", "nvidia", "status", "operational")),
                    nvidiaOpServers, nvidiaOpServers * 0.05, 1, intervalMs));
            if (nonOpServers > 0) {
                futureList.add(asyncMockAndBuild("server_total",
                        java.util.Collections.singletonList(createLabels("province", prov, "chip_type", "npu", "status", "not_operational")),
                        nonOpServers, 0, 1, intervalMs));
            }

            // ai_card_total: 910B npu在运 + nvidia在运
            int npuCards = (int) (totalCards * 0.8);
            int nvidiaCards = totalCards - npuCards;
            futureList.add(asyncMockAndBuild("ai_card_total",
                    java.util.Collections.singletonList(createLabels("province", prov, "chip_type", "npu", "chip_model", "910B", "status", "operational")),
                    npuCards, npuCards * 0.05, 1, intervalMs));
            futureList.add(asyncMockAndBuild("ai_card_total",
                    java.util.Collections.singletonList(createLabels("province", prov, "chip_type", "nvidia", "chip_model", "nvidia-H200", "status", "operational")),
                    nvidiaCards, nvidiaCards * 0.05, 1, intervalMs));
        }

        log.info("mockResourceTotalMetrics 推送资源总量指标, 覆盖{}个区域", PROVINCE_FULL_DATA.length);
        CompletableFuture.allOf(futureList.toArray(new CompletableFuture[0])).join();
    }

    // ===================== 3. 模型调用模拟数据 5min =====================

    /**
     * 生成模型调用指标的模拟数据（基于测试数据文档-算力应用场景使用情况）
     * <p>
     * 5项指标：model_invocation_total, model_invocation_failed_total,
     *         model_input_token_total, model_output_token_total, model_prefix_cache_token_total
     */
    public void mockModelInvocationMetrics() {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
        long intervalMs = 60 * 1000L;

        // 总部模型调用总量（数据来源：测试数据文档-算力应用场景使用情况，合计2880931次调用）
        // model_invocation_total
        futureList.add(asyncMockAndBuild("model_invocation_total",
                java.util.Collections.singletonList(createLabels("province", "1")),
                2880931, 2880931 * 0.01, 1, intervalMs));

        // model_invocation_failed_total（约0.5%失败率）
        futureList.add(asyncMockAndBuild("model_invocation_failed_total",
                java.util.Collections.singletonList(createLabels("province", "1")),
                14405, 14405 * 0.05, 1, intervalMs));

        // model_input_token_total（数据来源：测试数据文档，2944045382个token）
        futureList.add(asyncMockAndBuild("model_input_token_total",
                java.util.Collections.singletonList(createLabels("province", "1")),
                2.944045382E9, 2.944045382E9 * 0.01, 1, intervalMs));

        // model_output_token_total（数据来源：测试数据文档，421324228.6个token）
        futureList.add(asyncMockAndBuild("model_output_token_total",
                java.util.Collections.singletonList(createLabels("province", "1")),
                4.213242286E8, 4.213242286E8 * 0.01, 1, intervalMs));

        // model_prefix_cache_token_total（近似值，约为输入token的17%）
        futureList.add(asyncMockAndBuild("model_prefix_cache_token_total",
                java.util.Collections.singletonList(createLabels("province", "1")),
                5.0E8, 5.0E8 * 0.01, 1, intervalMs));

        log.info("mockModelInvocationMetrics 推送模型调用指标");
        CompletableFuture.allOf(futureList.toArray(new CompletableFuture[0])).join();
    }

    // ===================== 5. 全网省全量真实数据模拟推送 =====================

    /**
     * 省份数据常量
     * <p>
     * 格式：regionCode, 总算力(PFLOPS), 在运服务器数, 卡数, 算力利用率avg%, 算力峰值利用率max%, 显存利用率avg%, 工作时段利用率%, 非工作时段利用率%
     */
    private static final Object[][] PROVINCE_DATA = {
//            {"1",       1433.0,  1013, 7032,  5.37,  11.70, 3.04, 100.00, 55.41},
            {"110000",   97.67,    41,  376,  1.93,   4.61, 0.94,  76.00, 44.39},
            {"120000",   43.70,    44,  224,  3.90,   8.31, 2.27, 100.00, 28.36},
            {"130000",   50.71,    55,  292,  5.69,  11.10, 3.69, 100.00, 68.96},
            {"150000",   29.94,    15,  127,  7.59,  14.75, 4.94,  99.02, 44.45},
            {"140000",   41.10,    46,  386,  5.41,  10.28, 3.61, 100.00, 47.95},
            {"370000",  129.65,    70,  380, 14.88,  30.24, 9.20,  98.05, 56.80},
            {"310000",   27.82,    21,  116,  0.95,   3.25, 0.10,  97.86, 49.59},
            {"320000",  141.64,    80,  553,  7.12,  15.85, 3.89, 100.00, 52.52},
            {"330000",   97.55,    54,  498,  5.40,  13.02, 2.58, 100.00, 57.86},
            {"340000",  104.62,    58,  430,  6.51,  14.62, 3.51, 100.00, 66.81},
            {"350000",   38.15,    38,  189,  8.42,  12.88, 6.77, 100.00, 74.32},
            {"420000",   39.02,    23,  139,  4.69,  10.53, 2.53,  95.00, 56.64},
            {"430000",   38.92,    39,  256, 10.33,  17.09, 7.83, 100.00, 54.49},
            {"410000",   36.72,    30,  308,  6.43,  15.38, 3.12, 100.00, 68.30},
            {"360000",   54.97,    52,  304,  7.49,  15.60, 4.49, 100.00, 42.01},
            {"210000",   23.80,    16,  164,  3.92,  11.81, 1.00, 100.00, 62.95},
            {"220000",   31.62,    30,  234,  4.29,   9.43, 2.39, 100.00, 55.27},
            {"230000",   19.21,    13,  116,  3.44,   8.85, 1.44, 100.00, 68.92},
            {"610000",   49.04,    51,  260,  1.85,   5.69, 0.43, 100.00, 64.90},
            {"620000",   40.79,    25,  152, 14.96,  34.56, 7.71, 100.00, 73.88},
            {"630000",   26.04,    16,   92,  5.06,  13.17, 2.06,  97.00, 58.07},
            {"640000",   28.04,    21,  129,  1.76,   6.25, 0.10, 100.00, 50.08},
            {"650000",   71.37,    62,  428,  7.70,  14.65, 5.13, 100.00, 46.16},
            {"510000",   80.12,    47,  256,  3.02,   6.59, 1.70,  77.00, 47.00},
            {"500000",   55.06,    34,  212,  1.92,   6.16, 0.35, 100.00, 74.01},
            {"540000",   15.26,    16,   76,  0.35,   1.03, 0.10,  65.00, 29.40},
    };

    /**
     * 全量网省数据（含总部和直属单位），数据来源：测试数据文档
     * <p>
     * 格式：regionCode, 总算力PFLOPS, 总服务器数, 总卡数, 在运服务器数,
     *       算力利用率avg%, 算力峰值利用率max%, 显存利用率avg%, 工作时段%, 非工作时段%
     * <p>
     * 资源规模数据来源：全网算力监测情况表
     * 利用率数据来源：省侧/直属单位推理算力利用率表
     */
    private static final Object[][] PROVINCE_FULL_DATA = {
            // 总部（利用率取省侧合计均值）
//            {"1",       806.57,  285, 2003, 203,  5.37, 11.70,  3.04, 100.00, 55.41},
            // 省（市）公司
            {"110000",  114.15,   51,  376,  41,  1.93,  4.61,  0.94,  76.00, 44.39},
            {"120000",   43.70,   44,  224,  44,  3.90,  8.31,  2.27, 100.00, 28.36},
            {"130000",   50.71,   55,  292,  55,  5.69, 11.10,  3.69, 100.00, 68.96},
            {"150000",   51.42,   27,  190,  15,  7.59, 14.75,  4.94,  99.02, 44.45},
            {"140000",   68.46,   69,  386,  46,  5.41, 10.28,  3.61, 100.00, 47.95},
            {"370000",  129.65,   70,  380,  70, 14.88, 30.24,  9.20,  98.05, 56.80},
            {"310000",   27.82,   21,  116,  21,  0.95,  3.25,  0.10,  97.86, 49.59},
            {"320000",  141.64,   80,  553,  80,  7.12, 15.85,  3.89, 100.00, 52.52},
            {"330000",  110.65,   65,  498,  54,  5.40, 13.02,  2.58, 100.00, 57.86},
            {"340000",  106.96,   70,  430,  58,  6.51, 14.62,  3.51, 100.00, 66.81},
            {"350000",   38.15,   38,  189,  38,  8.42, 12.88,  6.77, 100.00, 74.32},
            {"420000",   39.02,   23,  139,  23,  4.69, 10.53,  2.53,  95.00, 56.64},
            {"430000",   43.41,   49,  256,  39, 10.33, 17.09,  7.83, 100.00, 54.49},
            {"410000",   72.44,   50,  308,  30,  6.43, 15.38,  3.12, 100.00, 68.30},
            {"360000",   60.09,   54,  304,  52,  7.49, 15.60,  4.49, 100.00, 42.01},
            {"210000",   38.60,   24,  164,  16,  3.92, 11.81,  1.00, 100.00, 62.95},
            {"220000",   49.54,   38,  234,  30,  4.29,  9.43,  2.39, 100.00, 55.27},
            {"230000",   38.22,   18,  116,  13,  3.44,  8.85,  1.44, 100.00, 68.92},
            {"610000",   49.05,   51,  260,  51,  1.85,  5.69,  0.43, 100.00, 64.90},
            {"620000",   40.79,   25,  152,  25, 14.96, 34.56,  7.71, 100.00, 73.88},
            {"630000",   26.04,   16,   92,  16,  5.06, 13.17,  2.06,  97.00, 58.07},
            {"640000",   28.04,   21,  129,  21,  1.76,  6.25,  0.10, 100.00, 50.08},
            {"650000",   79.88,   66,  428,  62,  7.70, 14.65,  5.13, 100.00, 46.16},
            {"510000",   71.68,   47,  256,  47,  3.02,  6.59,  1.70,  77.00, 47.00},
            {"500000",   55.06,   34,  212,  34,  1.92,  6.16,  0.35, 100.00, 74.01},
            {"540000",   15.26,   16,   76,  16,  0.35,  1.03,  0.10,  65.00, 29.40},
            // 直属单位
            {"900001",   88.10,   39,  296,  11, 23.18, 50.05, 13.24, 100.00, 54.42}, // 中国电科院
            {"900002",   11.18,   48,  172,  48,  8.84, 10.32,  5.37,  28.05,  5.75}, // 国网空间公司
            {"900003",    4.48,    2,   16,   2,  0.00,  0.00,  0.00,   0.00, 92.03}, // 国网数科公司
            {"900004",   64.96,   29,  232,   9, 10.77, 17.98,  7.35, 100.00, 81.38}, // 国网客服中心
            {"900005",   12.03,    7,   56,   0,  0.00,  0.00,  0.00,   0.00,  0.00}, // 国网新源集团
            {"900006",    1.024,   2,    8,   0,  0.00,  0.00,  0.00,   0.00,  0.00}, // 国网能研院
    };

    /**
     * 模拟数据构建器函数式接口
     * <p>
     * 统一 asyncMockAndBuild 和 asyncMockAndPushToPrometheus 的调用签名，
     * 便于 {@link #mockAllProvincesRealMetricsInternal} 复用省份数据遍历逻辑。
     */
    @FunctionalInterface
    private interface MockMetricBuilder {
        CompletableFuture<Map<String, Object>> build(
                String targetMetric,
                List<Map<String, String>> labelCombinations,
                double baseValue, double variance,
                int pointCount, long intervalMs);
    }

    /**
     * 按照文档真实数据，为所有网省生成并推送指标到VictoriaMetrics（默认原值模式）
     */
    public void mockAllProvincesRealMetrics() {
        mockAllProvincesRealMetrics(false);
    }

    /**
     * 按照文档真实数据，为所有网省生成并推送指标到VictoriaMetrics
     *
     * @param withVariance true=波动模式；false=原值模式（variance=0，精确推送文档原始值）
     */
    public void mockAllProvincesRealMetrics(boolean withVariance) {
        mockAllProvincesRealMetricsInternal(withVariance, this::asyncMockAndBuild);
        log.info("mockAllProvincesRealMetrics 全量省份数据推送到VictoriaMetrics完成, withVariance={}", withVariance);
    }

    /**
     * 按照文档真实数据，为所有网省生成指标并通过 Prometheus Remote Write 协议推送到指定 Prometheus 实例
     * <p>
     * 数据和标签与 {@link #mockAllProvincesRealMetrics(boolean)} 完全一致，
     * 区别在于推送目标为 Prometheus Remote Write 端点。
     *
     * @param withVariance true=波动模式；false=原值模式
     * @param prometheusUrl Prometheus 实例地址（如 http://10.149.157.101:9090）
     */
    public void mockAllProvincesRealMetricsToPrometheus(boolean withVariance, String prometheusUrl) {
        MockMetricBuilder prometheusBuilder = (metric, labels, base, v, points, interval) ->
                asyncMockAndPushToPrometheus(metric, labels, base, v, points, interval, prometheusUrl);
        mockAllProvincesRealMetricsInternal(withVariance, prometheusBuilder);
        log.info("mockAllProvincesRealMetricsToPrometheus 全量省份数据推送到Prometheus完成, url={}, withVariance={}", prometheusUrl, withVariance);
    }

    /**
     * 全量网省真实数据模拟推送核心逻辑（支持不同推送目标）
     * <p>
     * 通过 {@link MockMetricBuilder} 函数式接口，将省份数据遍历逻辑与推送目标解耦：
     * <ul>
     *   <li>推 VictoriaMetrics → 传入 this::asyncMockAndBuild</li>
     *   <li>推 Prometheus Remote Write → 传入 prometheusUrl 对应的 builder</li>
     * </ul>
     *
     * @param withVariance true=波动模式；false=原值模式
     * @param builder      模拟数据构建器，决定推送目标
     */
    private void mockAllProvincesRealMetricsInternal(boolean withVariance, MockMetricBuilder builder) {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
        long intervalMs = 60 * 1000L;

        // ---- computing_power_total：逐省推送，baseValue取真实算力值 ----
        for (Object[] row : PROVINCE_FULL_DATA) {
            String prov = (String) row[0];
            double totalPflops = ((Number) row[1]).doubleValue();
            futureList.add(builder.build("computing_power_total",
                    java.util.Collections.singletonList(createLabels("province", prov)),
                    totalPflops, withVariance ? totalPflops * 0.01 : 0, 1, intervalMs));
        }

        // ---- computing_power_allocated_total：已分配算力 = 总算力 × 算力利用率 / 100 ----
        for (Object[] row : PROVINCE_FULL_DATA) {
            String prov = (String) row[0];
            double totalPflops     = ((Number) row[1]).doubleValue();
            double utilizationPct  = ((Number) row[5]).doubleValue();
            double allocatedPflops = totalPflops * utilizationPct / 100.0;
            futureList.add(builder.build("computing_power_allocated_total",
                    java.util.Collections.singletonList(createLabels("province", prov)),
                    allocatedPflops, withVariance ? allocatedPflops * 0.01 : 0, 1, intervalMs));
        }

        // ---- server_total（npu在运 + nvidia在运） ----
        for (Object[] row : PROVINCE_FULL_DATA) {
            String prov = (String) row[0];
            int serverCount = ((Number) row[2]).intValue();
            int opServers = ((Number) row[4]).intValue();
            int nonOpServers = serverCount - opServers;
            int npuOpServers = (int) (opServers * 0.8);
            int nvidiaOpServers = opServers - npuOpServers;
            // 在运服务器
            futureList.add(builder.build("server_total",
                    java.util.Collections.singletonList(createLabels("province", prov, "chip_type", "npu", "chip_model", "910B", "status", "operational")),
                    npuOpServers, withVariance ? npuOpServers * 0.05 : 0, 1, intervalMs));
            futureList.add(builder.build("server_total",
                    java.util.Collections.singletonList(createLabels("province", prov, "chip_type", "nvidia", "chip_model", "nvidia-H200", "status", "operational")),
                    nvidiaOpServers, withVariance ? nvidiaOpServers * 0.05 : 0, 1, intervalMs));
            // 未投运服务器
            if (nonOpServers > 0) {
                futureList.add(builder.build("server_total",
                        java.util.Collections.singletonList(createLabels("province", prov, "chip_type", "npu", "chip_model", "910B", "status", "not_operational")),
                        nonOpServers, 0, 1, intervalMs));
            }
        }

        // ---- ai_card_total（910B npu在运 + nvidia-H200在运） ----
        for (Object[] row : PROVINCE_FULL_DATA) {
            String prov = (String) row[0];
            int cardCount = ((Number) row[3]).intValue();
            int npuCards = (int) (cardCount * 0.8);
            int nvidiaCards = cardCount - npuCards;
            futureList.add(builder.build("ai_card_total",
                    java.util.Collections.singletonList(createLabels("province", prov, "chip_type", "npu", "chip_model", "910B", "status", "operational")),
                    npuCards, withVariance ? npuCards * 0.05 : 0, 1, intervalMs));
            futureList.add(builder.build("ai_card_total",
                    java.util.Collections.singletonList(createLabels("province", prov, "chip_type", "nvidia", "chip_model", "nvidia-H200", "status", "operational")),
                    nvidiaCards, withVariance ? nvidiaCards * 0.05 : 0, 1, intervalMs));
        }

        // ---- ai_card_power_utilization（avg & max）----
        for (Object[] row : PROVINCE_FULL_DATA) {
            String prov = (String) row[0];
            double avgUtil = ((Number) row[5]).doubleValue();
            double maxUtil = ((Number) row[6]).doubleValue();
            // npu 910B
            futureList.add(builder.build("ai_card_power_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "avg", "chip_type", "npu", "chip_model", "910B")),
                    avgUtil, withVariance ? avgUtil * 0.05 : 0, 1, intervalMs));
            futureList.add(builder.build("ai_card_power_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "max", "chip_type", "npu", "chip_model", "910B")),
                    maxUtil, withVariance ? maxUtil * 0.05 : 0, 1, intervalMs));
            // nvidia H200
            futureList.add(builder.build("ai_card_power_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "avg", "chip_type", "nvidia", "chip_model", "nvidia-H200")),
                    avgUtil, withVariance ? avgUtil * 0.05 : 0, 1, intervalMs));
            futureList.add(builder.build("ai_card_power_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "max", "chip_type", "nvidia", "chip_model", "nvidia-H200")),
                    maxUtil, withVariance ? maxUtil * 0.05 : 0, 1, intervalMs));
        }

        // ---- ai_card_memory_utilization（avg）----
        for (Object[] row : PROVINCE_FULL_DATA) {
            String prov = (String) row[0];
            double memUtil = ((Number) row[7]).doubleValue();
            // npu 910B
            futureList.add(builder.build("ai_card_memory_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "avg", "chip_type", "npu", "chip_model", "910B")),
                    memUtil, withVariance ? memUtil * 0.05 : 0, 1, intervalMs));
            // nvidia H200
            futureList.add(builder.build("ai_card_memory_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "avg", "chip_type", "nvidia", "chip_model", "nvidia-H200")),
                    memUtil, withVariance ? memUtil * 0.05 : 0, 1, intervalMs));
        }

        // ---- ai_card_time_power_utilization（工作时段on + 非工作时段off 分开推送，避免重复时间戳）----
        for (Object[] row : PROVINCE_FULL_DATA) {
            String prov = (String) row[0];
            double workOn  = ((Number) row[8]).doubleValue();
            double workOff = ((Number) row[9]).doubleValue();
            // npu 910B
            futureList.add(builder.build("ai_card_time_power_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "work", "on", "chip_type", "npu", "chip_model", "910B")),
                    workOn, withVariance ? workOn * 0.05 : 0, 1, intervalMs));
            futureList.add(builder.build("ai_card_time_power_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "work", "off", "chip_type", "npu", "chip_model", "910B")),
                    workOff, withVariance ? workOff * 0.05 : 0, 1, intervalMs));
            // nvidia H200
            futureList.add(builder.build("ai_card_time_power_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "work", "on", "chip_type", "nvidia", "chip_model", "nvidia-H200")),
                    workOn, withVariance ? workOn * 0.05 : 0, 1, intervalMs));
            futureList.add(builder.build("ai_card_time_power_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "work", "off", "chip_type", "nvidia", "chip_model", "nvidia-H200")),
                    workOff, withVariance ? workOff * 0.05 : 0, 1, intervalMs));
        }

        // ---- cpu_utilization（按算力利用率的60%近似）----
        for (Object[] row : PROVINCE_FULL_DATA) {
            String prov = (String) row[0];
            double avgUtil = ((Number) row[5]).doubleValue();
            double maxUtil = ((Number) row[6]).doubleValue();
            double cpuAvg = avgUtil * 0.6;
            double cpuMax = maxUtil * 0.6;
            futureList.add(builder.build("cpu_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "avg")),
                    cpuAvg, withVariance ? cpuAvg * 0.05 : 0, 1, intervalMs));
            futureList.add(builder.build("cpu_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "max")),
                    cpuMax, withVariance ? cpuMax * 0.05 : 0, 1, intervalMs));
        }

        // ---- memory_utilization（按显存利用率的1.5/2倍近似）----
        for (Object[] row : PROVINCE_FULL_DATA) {
            String prov = (String) row[0];
            double memUtil = ((Number) row[7]).doubleValue();
            double memAvg = memUtil * 1.5;
            double memMax = memUtil * 2.0;
            futureList.add(builder.build("memory_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "avg")),
                    memAvg, withVariance ? memAvg * 0.05 : 0, 1, intervalMs));
            futureList.add(builder.build("memory_utilization",
                    java.util.Collections.singletonList(createLabels("province", prov, "type", "max")),
                    memMax, withVariance ? memMax * 0.05 : 0, 1, intervalMs));
        }

        // ---- model_invocation 相关指标（仅总部 province="1"）----
        // model_invocation_total
        futureList.add(builder.build("model_invocation_total",
                java.util.Collections.singletonList(createLabels("province", "1")),
                2880931, withVariance ? 2880931 * 0.01 : 0, 1, intervalMs));
        // model_invocation_failed_total（约0.5%失败率）
        futureList.add(builder.build("model_invocation_failed_total",
                java.util.Collections.singletonList(createLabels("province", "1")),
                14405, withVariance ? 14405 * 0.05 : 0, 1, intervalMs));
        // model_input_token_total
        futureList.add(builder.build("model_input_token_total",
                java.util.Collections.singletonList(createLabels("province", "1")),
                2.944045382E9, withVariance ? 2.944045382E9 * 0.01 : 0, 1, intervalMs));
        // model_output_token_total
        futureList.add(builder.build("model_output_token_total",
                java.util.Collections.singletonList(createLabels("province", "1")),
                4.213242286E8, withVariance ? 4.213242286E8 * 0.01 : 0, 1, intervalMs));
        // model_prefix_cache_token_total（近似值，约为输入token的17%）
        futureList.add(builder.build("model_prefix_cache_token_total",
                java.util.Collections.singletonList(createLabels("province", "1")),
                5.0E8, withVariance ? 5.0E8 * 0.01 : 0, 1, intervalMs));

        // ---- base info 相关指标（仅总部 province="1"）----
        // model_total
        futureList.add(builder.build("model_total",
                java.util.Collections.singletonList(createLabels("province", "1", "category", "semantic", "active", "true")),
                22, withVariance ? 1 : 0, 1, intervalMs));
        futureList.add(builder.build("model_total",
                java.util.Collections.singletonList(createLabels("province", "1", "category", "multimodal", "active", "true")),
                1, 0, 1, intervalMs));
        // model_business_app
        futureList.add(builder.build("model_business_app",
                java.util.Collections.singletonList(createLabels("province", "1")),
                30, withVariance ? 2 : 0, 1, intervalMs));

        log.info("mockAllProvincesRealMetricsInternal 开始推送全量省份数据, withVariance={}, 任务数={}", withVariance, futureList.size());
        CompletableFuture.allOf(futureList.toArray(new CompletableFuture[0])).join();
    }

    // ===================== 4. 基础元数据模拟数据 1h =====================

    /**
     * 生成基础元数据指标的模拟数据（基于测试数据文档-总部推理算力大模型调用情况）
     * <p>
     * 2项指标：model_total（按分类统计）, model_business_app（业务应用数）
     */
    public void mockBaseInfoMetrics() {
        List<CompletableFuture<Map<String, Object>>> futureList = new ArrayList<>();
        long intervalMs = 60 * 1000L;

        // model_total - 总部（数据来源：测试数据文档-总部推理算力大模型调用情况，23个活跃模型：22语义+1多模态）
        futureList.add(asyncMockAndBuild("model_total",
                java.util.Collections.singletonList(createLabels("province", "1", "category", "semantic", "active", "true")),
                22, 1, 1, intervalMs));
        futureList.add(asyncMockAndBuild("model_total",
                java.util.Collections.singletonList(createLabels("province", "1", "category", "multimodal", "active", "true")),
                1, 0, 1, intervalMs));

        // model_business_app - 总部（数据来源：测试数据文档-算力应用场景使用情况，共30个应用）
        futureList.add(asyncMockAndBuild("model_business_app",
                java.util.Collections.singletonList(createLabels("province", "1")),
                30, 2, 1, intervalMs));

        log.info("mockBaseInfoMetrics 推送基础元数据指标");
        CompletableFuture.allOf(futureList.toArray(new CompletableFuture[0])).join();
    }
}
