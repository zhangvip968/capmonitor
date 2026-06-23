package com.nari.cap.domain.prometheus.service;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.nari.cap.domain.metric.model.entity.PromMetricLib;
import com.nari.cap.domain.metric.model.entity.PromRegion;
import com.nari.cap.domain.metric.service.PromMetricLibService;
import com.nari.cap.domain.metric.service.PromRegionService;
import com.nari.cap.domain.prometheus.adapter.repository.IPromMetricLibRepository;
import com.nari.cap.domain.prometheus.adapter.repository.IPrometheusRepository;
import com.nari.cap.domain.prometheus.adapter.repository.IVictoriaMetricsRepository;
import com.nari.cap.domain.prometheus.model.entity.PromMetricLibEntity;
import com.nari.cap.domain.prometheus.model.valobj.*;
import com.nari.cap.types.common.DashboardConstant;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;

/**
 * Prometheus指标查询与推送服务
 * <p>
 * 核心业务服务，提供以下能力：
 * <ul>
 *   <li>即时查询 - 从Prometheus查询指标数据</li>
 *   <li>区间查询 - 从Prometheus查询一段时间范围的指标数据</li>
 *   <li>指标转换查询 - 查询后替换指标名称（__name__→hqMetricCode）和标签名称（labelKey→中文名）</li>
 *   <li>推送单指标 - 查询→转换→拼接JSON→推送到VictoriaMetrics</li>
 *   <li>批量推送 - 推送所有启用指标到VictoriaMetrics</li>
 * </ul>
 * <p>
 * 数据流：
 * <pre>
 *   prom_metric_lib表 → PromMetricLibEntity → Prometheus查询 → 指标名/标签名替换 → JSON行格式 → VictoriaMetrics
 * </pre>
 *
 * @see com.nari.cap.domain.prometheus.model.entity.PromMetricLibEntity
 * @see com.nari.cap.domain.prometheus.adapter.repository.IVictoriaMetricsRepository
 */
@Slf4j
@Service
public class PrometheusService {

    @Resource
    private IPrometheusRepository prometheusRepository;

    @Resource
    private IVictoriaMetricsRepository victoriaMetricsRepository;

    @Resource
    private IPromMetricLibRepository promMetricLibRepository;

    @Resource
    private PromMetricLibService promMetricLibService;

    @Resource
    private PromRegionService promRegionService;

    @Resource
    @Qualifier("metricCollectPool")
    private ExecutorService collectPool;

    // ==================== 即时查询 ====================

    /**
     * 即时查询Prometheus指标数据
     * <p>
     * 根据指标名和区域查询指标库获取PromQL，执行即时查询，
     * 返回第一个时间序列的采样值和时间戳。
     *
     * @param metricName 指标英文名称
     * @param regionCode 网省编码
     * @param time       查询时间戳（可选）
     * @return 采样结果，查询无数据时返回null
     */
    public MetricsResultVO instantQuery(String metricName, String regionCode, String time) {
        PromMetricLib result = queryPromMetricLib(metricName, regionCode);
        if (result == null) {
            return null;
        }
        PrometheusQueryVO queryVO = PrometheusQueryVO.builder()
                .query(result.getPromql())
                .time(time)
                .build();
        PrometheusResultVO resultVO = prometheusRepository.query(queryVO);
        if (resultVO == null || !DashboardConstant.SUCCESS.equals(resultVO.getStatus())) {
            return null;
        }
        return buildInstantResult(resultVO, result.getUnit());
    }

    /**
     * 区间查询Prometheus指标数据
     *
     * @param metricName 指标英文名称
     * @param regionCode 网省编码
     * @param start      开始时间
     * @param end        结束时间
     * @param step       步长值
     * @param unit       步长单位（s/m/h/d/w/y）
     * @return 采样结果列表
     */
    public List<MetricsResultVO> rangeQuery(String metricName, String regionCode, String start, String end, String step, String unit) {
        PromMetricLib result = queryPromMetricLib(metricName, regionCode);
        if (result == null) {
            return Collections.emptyList();
        }
        PrometheusRangeQueryVO rangeQueryVO = PrometheusRangeQueryVO.builder()
                .query(result.getPromql())
                .start(start)
                .end(end)
                .step(step + unit)
                .build();
        PrometheusResultVO resultVO = prometheusRepository.queryRange(rangeQueryVO);
        if (resultVO == null || !DashboardConstant.SUCCESS.equals(resultVO.getStatus())) {
            return Collections.emptyList();
        }
        return buildRangeResult(resultVO, result.getUnit());
    }

    // ==================== 指标转换查询 ====================

    /**
     * 查询单个指标并替换指标名称和标签名称（即时查询，无变量替换）
     * <p>
     * 兼容旧接口，不传入 variables 时等效于 variables=null。
     *
     * @param metricName 指标英文名称
     * @param regionCode 网省编码
     * @param time       查询时间戳（可选）
     * @return 替换后的查询结果，无数据时返回null
     */
    public PrometheusResultVO queryWithMetricTransform(String metricName, String regionCode, String time) {
        return queryWithMetricTransform(metricName, regionCode, time, null);
    }

    /**
     * 查询单个指标并替换指标名称和标签名称（即时查询）
     * <p>
     * 完整流程：查询配置→替换变量→查询Prometheus→替换指标名/标签名
     *
     * @param metricName 指标英文名称
     * @param regionCode 网省编码
     * @param time       查询时间戳（可选）
     * @param variables  PromQL变量映射（可为空）
     * @return 替换后的查询结果，无数据时返回null
     */
    public PrometheusResultVO queryWithMetricTransform(String metricName, String regionCode,
                                                       String time, Map<String, String> variables) {
        PromMetricLibEntity entity = promMetricLibRepository.queryByRegionAndMetricName(regionCode, metricName);
        if (entity == null) {
            log.warn("Metric config not found, metricName={}, region={}", metricName, regionCode);
            return null;
        }
        return queryAndTransformEntity(entity, time, regionCode, variables);
    }

    /**
     * 查询单个指标并替换指标名称和标签名称（即时查询，可选数据源）
     *
     * @param metricName         指标英文名称
     * @param regionCode         网省编码
     * @param time               查询时间戳（可选）
     * @param variables          PromQL变量映射（可为空）
     * @param useVictoriaMetrics true-查询VictoriaMetrics，false-查询Prometheus
     * @return 替换后的查询结果，无数据时返回null
     */
    public PrometheusResultVO queryWithMetricTransform(String metricName, String regionCode,
                                                       String time, Map<String, String> variables,
                                                       boolean useVictoriaMetrics) {
        PromMetricLibEntity entity = promMetricLibRepository.queryByRegionAndMetricName(regionCode, metricName);
        if (entity == null) {
            log.warn("Metric config not found, metricName={}, region={}", metricName, regionCode);
            return null;
        }
        return queryAndTransformEntity(entity, time, regionCode, variables, useVictoriaMetrics);
    }

    /**
     * 查询并替换指标名称和标签名称（区间查询，无变量替换）
     * <p>
     * 兼容旧接口，不传入 variables 时等效于 variables=null。
     *
     * @param metricName 指标英文名称
     * @param regionCode 网省编码
     * @param start      开始时间
     * @param end        结束时间
     * @param step       步长
     * @return 替换后的查询结果，无数据时返回null
     */
    public PrometheusResultVO rangeQueryWithMetricTransform(String metricName, String regionCode,
                                                            String start, String end, String step) {
        return rangeQueryWithMetricTransform(metricName, regionCode, start, end, step, null);
    }

    /**
     * 查询并替换指标名称和标签名称（区间查询）
     * <p>
     * 支持前端传入变量替换PromQL中的占位符（如 $cluster、$host_name）。
     *
     * @param metricName 指标英文名称
     * @param regionCode 网省编码
     * @param start      开始时间
     * @param end        结束时间
     * @param step       步长
     * @param variables  PromQL变量映射（可为空），key为变量名，value为替换值
     * @return 替换后的查询结果，无数据时返回null
     */
    public PrometheusResultVO rangeQueryWithMetricTransform(String metricName, String regionCode,
                                                            String start, String end, String step,
                                                            Map<String, String> variables) {
        PromMetricLibEntity entity = promMetricLibRepository.queryByRegionAndMetricName(regionCode, metricName);
        if (entity == null) {
            log.warn("Metric config not found, metricName={}, region={}", metricName, regionCode);
            return null;
        }
        return rangeQueryAndTransformEntity(entity, regionCode, start, end, step, variables);
    }

    /**
     * 查询并替换指标名称和标签名称（区间查询，可选数据源）
     *
     * @param metricName         指标英文名称
     * @param regionCode         网省编码
     * @param start              开始时间
     * @param end                结束时间
     * @param step               步长
     * @param variables          PromQL变量映射（可为空）
     * @param useVictoriaMetrics true-查询VictoriaMetrics，false-查询Prometheus
     * @return 替换后的查询结果，无数据时返回null
     */
    public PrometheusResultVO rangeQueryWithMetricTransform(String metricName, String regionCode,
                                                            String start, String end, String step,
                                                            Map<String, String> variables,
                                                            boolean useVictoriaMetrics) {
        PromMetricLibEntity entity = promMetricLibRepository.queryByRegionAndMetricName(regionCode, metricName);
        if (entity == null) {
            log.warn("Metric config not found, metricName={}, region={}", metricName, regionCode);
            return null;
        }
        return rangeQueryAndTransformEntity(entity, regionCode, start, end, step, variables, useVictoriaMetrics);
    }

    // ==================== 批量查询 ====================

    /**
     * 根据区域查询所有启用指标的转换后数据（即时查询）
     * <p>
     * 遍历 prom_metric_lib 表中指定 region 且 status=1 的指标配置，
     * 逐一执行 查询配置→替换变量→查询Prometheus→替换指标名/标签名 流程，
     * 将所有指标的转换结果合并到一个 PrometheusResultVO 中返回。
     * <p>
     * 每个指标独立查询，互不影响：
     * <ul>
     *   <li>某个指标查询失败不影响其他指标</li>
     *   <li>查询失败的指标会记录warn日志并跳过</li>
     * </ul>
     *
     * @param regionCode 网省编码
     * @param time       查询时间戳（可选）
     * @param variables  PromQL变量映射（可为空），所有指标共用同一套变量
     * @return 合并后的查询结果，包含所有成功查询的指标数据；无数据时返回status=success的空结果
     */
    public PrometheusResultVO queryAllMetricsWithTransform(String regionCode, String time,
                                                           Map<String, String> variables) {
        BatchQueryResult batchResult = batchQueryAndTransform(regionCode, time, variables);
        if (batchResult.total == 0) {
            return buildEmptyResult();
        }
        return batchResult.toMergedResult();
    }

    /**
     * 根据区域查询所有启用指标的转换后数据，并推送到VictoriaMetrics
     * <p>
     * 完整流程：
     * <ol>
     *   <li>查询该区域所有启用指标配置</li>
     *   <li>逐个执行：替换PromQL变量→查询Prometheus→替换指标名/标签名</li>
     *   <li>将所有指标的转换结果合并为一个VictoriaMetrics JSON行格式数据并推送</li>
     * </ol>
     * <p>
     * 返回的Map包含：
     * <ul>
     *   <li>"data" - 合并后的PrometheusResultVO查询结果</li>
     *   <li>"pushSuccess" - 推送是否成功（Boolean）</li>
     *   <li>"total" - 总指标数</li>
     *   <li>"successCount" - 查询成功数</li>
     *   <li>"failCount" - 查询失败数</li>
     * </ul>
     *
     * @param regionCode 网省编码
     * @param time       查询时间戳（可选）
     * @param variables  PromQL变量映射（可为空）
     * @return 包含转换数据、推送结果和统计信息；无启用指标时返回空结果
     */
    public Map<String, Object> queryAllAndPushMetrics(String regionCode, String time,
                                                      Map<String, String> variables) {
        BatchQueryResult batchResult = batchQueryAndTransform(regionCode, time, variables);
        if (batchResult.total == 0) {
            Map<String, Object> emptyResult = new LinkedHashMap<>();
            emptyResult.put("data", buildEmptyResult());
            emptyResult.put("pushSuccess", false);
            emptyResult.put("total", 0);
            emptyResult.put("successCount", 0);
            emptyResult.put("failCount", 0);
            return emptyResult;
        }

        // 推送到VictoriaMetrics
        PrometheusResultVO mergedResult = batchResult.toMergedResult();
        boolean pushSuccess = false;
        if (!batchResult.allResults.isEmpty()) {
            String jsonLines = convertToVictoriaMetricsJson(mergedResult);
            if (jsonLines != null && !jsonLines.trim().isEmpty()) {
                log.info("Pushing all metrics to VictoriaMetrics, region={}, totalTimeSeries={}",
                        regionCode, batchResult.allResults.size());
                pushSuccess = victoriaMetricsRepository.pushJsonData(jsonLines);
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("data", mergedResult);
        result.put("pushSuccess", pushSuccess);
        result.put("total", batchResult.total);
        result.put("successCount", batchResult.successCount);
        result.put("failCount", batchResult.failCount);
        return result;
    }

    // ==================== VictoriaMetrics推送 ====================

    /**
     * 查询单个指标→转换→推送到VictoriaMetrics，同时返回转换后数据和推送结果
     * <p>
     * 完整流程：
     * <ol>
     *   <li>查询指标配置→替换PromQL变量→查询Prometheus→替换指标名/标签名</li>
     *   <li>将转换后的数据拼接为VictoriaMetrics JSON行格式并推送</li>
     * </ol>
     * <p>
     * 返回的Map包含：
     * <ul>
     *   <li>"data" - 转换后的PrometheusResultVO查询结果</li>
     *   <li>"pushSuccess" - 推送是否成功（Boolean）</li>
     * </ul>
     *
     * @param metricName 指标英文名称
     * @param regionCode 网省编码
     * @param time       查询时间戳（可选）
     * @param variables  PromQL变量映射（可为空）
     * @return 包含转换数据和推送结果，查询无数据时返回null
     */
    public Map<String, Object> queryAndPushMetric(String metricName, String regionCode,
                                                   String time, Map<String, String> variables) {
        PromMetricLibEntity entity = promMetricLibRepository.queryByRegionAndMetricName(regionCode, metricName);
        if (entity == null) {
            log.warn("Metric config not found, metricName={}, region={}", metricName, regionCode);
            return null;
        }
        return queryAndPushMetric(entity, variables, metricName, regionCode, time);
    }

    public Map<String, Object> queryAndPushMetric(PromMetricLibEntity entity, Map<String, String> variables,String metricName, String regionCode,
                                                   String time) {
        PrometheusResultVO transformedVO = queryAndTransformEntity(entity, time, regionCode, variables);
        if (transformedVO == null || transformedVO.getResult() == null || transformedVO.getResult().isEmpty()) {
            log.warn("No data after transform, metricName={}, region={}", metricName, regionCode);
            return null;
        }

        String jsonLines = convertToVictoriaMetricsJson(transformedVO);
        boolean pushSuccess = false;
        if (jsonLines != null && !jsonLines.trim().isEmpty()) {
            log.info("Pushing metric to VictoriaMetrics, metricName={}, region={}", metricName, regionCode);
            pushSuccess = victoriaMetricsRepository.pushJsonData(jsonLines);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("data", transformedVO);
        result.put("pushSuccess", pushSuccess);
        return result;
    }
    /**
     * 查询单个指标→转换→拼接JSON→推送到VictoriaMetrics（仅返回推送结果）
     * <p>
     * 兼容旧接口，只返回推送是否成功，不返回转换后的数据。
     *
     * @param metricName 指标英文名称
     * @param regionCode 网省编码
     * @param start      开始时间
     * @param end        结束时间
     * @param step       步长（如 "1m"、"5m"）
     * @param variables  PromQL变量映射（可为空）
     * @return true-推送成功，false-推送失败
     * @see #queryAndPushMetric(String, String, String, Map)
     */
    public boolean pushMetricToVictoriaMetrics(String metricName, String regionCode,
                                               String start, String end, String step,
                                               Map<String, String> variables) {
        PromMetricLibEntity entity = promMetricLibRepository.queryByRegionAndMetricName(regionCode, metricName);
        if (entity == null) {
            log.warn("Metric config not found, metricName={}, region={}", metricName, regionCode);
            return false;
        }
        return pushEntityToVictoriaMetrics(entity, start, end, step, variables);
    }

    /**
     * 查询单个指标→转换→拼接JSON→推送到VictoriaMetrics（无变量替换）
     * <p>
     * 兼容旧接口，不传入 variables 时等效于 variables=null。
     *
     * @param metricName 指标英文名称
     * @param regionCode 网省编码
     * @param start      开始时间
     * @param end        结束时间
     * @param step       步长（如 "1m"、"5m"）
     * @return true-推送成功，false-推送失败
     * @see #pushMetricToVictoriaMetrics(String, String, String, String, String, Map)
     */
    public boolean pushMetricToVictoriaMetrics(String metricName, String regionCode,
                                               String start, String end, String step) {
        return pushMetricToVictoriaMetrics(metricName, regionCode, start, end, step, null);
    }

    /**
     * 批量推送所有启用指标到VictoriaMetrics
     * <p>
     * 遍历 prom_metric_lib 表中所有 status=1 的指标配置，
     * 逐一执行 查询→转换→推送 流程。
     * <p>
     * 返回结果包含每个指标的推送状态，便于排查失败指标。
     *
     * @param start 开始时间
     * @param end   结束时间
     * @param step  步长（如 "1m"、"5m"）
     * @return 推送结果列表，包含每个指标的名称、区域和推送是否成功
     */
    public List<Map<String, Object>> pushAllMetricsToVictoriaMetrics(String start, String end, String step,
                                                                      Map<String, String> variables) {
        List<PromMetricLibEntity> entities = promMetricLibRepository.queryEnabledMetrics();
        if (entities == null || entities.isEmpty()) {
            log.warn("No enabled metrics found");
            return Collections.emptyList();
        }

        List<Map<String, Object>> results = new ArrayList<>();
        int successCount = 0;
        int failCount = 0;

        // 直接使用已查询的entity，避免重复DB查询
        for (PromMetricLibEntity entity : entities) {
            Map<String, Object> pushResult = new LinkedHashMap<>();
            pushResult.put("metricName", entity.getMetricName());
            pushResult.put("region", entity.getRegion());
            pushResult.put("hqMetricCode", entity.getHqMetricCode());

            try {
                boolean success = pushEntityToVictoriaMetrics(entity, start, end, step, variables);
                pushResult.put("success", success);
                if (success) { successCount++; } else { failCount++; }
            } catch (Exception e) {
                log.error("Push metric failed, metricName={}, region={}",
                        entity.getMetricName(), entity.getRegion(), e);
                pushResult.put("success", false);
                pushResult.put("error", e.getMessage());
                failCount++;
            }
            results.add(pushResult);
        }

        log.info("Push all metrics completed, total={}, success={}, fail={}", entities.size(), successCount, failCount);
        return results;
    }

    // ==================== 公共转换方法 ====================

    /**
     * 替换PromQL中的变量占位符
     * <p>
     * PromQL模板中可能包含类似 $cluster、$host_name 的变量占位符，
     * 此方法根据前端传入的参数映射，将占位符替换为实际值。
     * <p>
     * 替换规则：
     * <ul>
     *   <li>遍历 variables 映射表，将 PromQL 中所有出现的 ${key} 和 $key 格式替换为对应值</li>
     *   <li>例如 variables={"cluster":"prod-cluster","host_name":"node1"} 时，
     *       PromQL 中的 $cluster → prod-cluster，$host_name → node1</li>
     *   <li>variables 为空或null时，返回原始promql不做替换</li>
     * </ul>
     * <p>
     * 典型使用场景：
     * <pre>
     *   原始promql: isolate_container_request_gpu_utilization{node=~"$host_name",prometheus_from=~"$cluster"}
     *   variables: {"host_name":"node1|node2", "cluster":"cluster-a"}
     *   替换结果: isolate_container_request_gpu_utilization{node=~"node1|node2",prometheus_from=~"cluster-a"}
     * </pre>
     *
     * @param promql     原始PromQL语句，可能包含 $xxx 或 ${xxx} 格式的占位符
     * @param variables  变量映射，key为占位符名称（不含$），value为替换值
     * @return 替换后的PromQL语句；variables为空时返回原始promql
     */
    /**
     * 替换PromQL中的变量占位符，并自动清理未解析的变量
     * <p>
     * 支持两种占位符格式：{@code $key} 和 {@code ${key}}。
     * 替换完成后，若仍有未解析的变量残留（调用方未提供对应值），
     * 则自动移除包含该变量的标签过滤器（如 {@code province="$province"}），
     * 避免将字面量 {@code "$province"} 发送给 VM 导致查无数据。
     *
     * @param promql    原始PromQL语句
     * @param variables 变量映射，key为变量名，value为替换值
     * @return 替换并清理后的PromQL语句
     */
    public String resolvePromqlVariables(String promql, Map<String, String> variables) {
        if (promql == null || promql.trim().isEmpty()) {
            return promql;
        }

        String resolved = promql;

        // 1. 替换已提供的变量
        if (variables != null && !variables.isEmpty()) {
            for (Map.Entry<String, String> entry : variables.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();
                if (key == null || key.trim().isEmpty()) {
                    continue;
                }
                // 优先替换 ${key} 格式（带花括号的显式格式）
                resolved = resolved.replace("${" + key + "}", value != null ? value : "");
                // 再替换 $key 格式（不带花括号的隐式格式，匹配$后跟变量名直到非单词字符边界）
                // 使用正则确保只替换完整的变量名，避免 $host 替换掉 $host_name 中的前缀
                resolved = resolved.replaceAll("\\$" + key + "(?![a-zA-Z0-9_])", value != null ? value.replace("$", "\\$") : "");
            }
        }

        // 2. 清理未解析的变量：移除值中包含 $variable 占位符的标签过滤器
        //    匹配 key=~"...$var..."、key="...$var..."、key!="...$var..."、key!~"...$var..." 四种操作符
        //    如 cluster=~"$cluster" 在 variables 为空时整体移除，避免字面量查询
        String UNRESOLVED_VAR_FILTER = "\\w+\\s*[=!]=?~?\\s*\"[^\"]*\\$[a-zA-Z_][^\"]*\"";
        resolved = resolved.replaceAll(UNRESOLVED_VAR_FILTER + "\\s*,?\\s*", "");
        //    匹配前面有逗号的情况
        resolved = resolved.replaceAll(",\\s*" + UNRESOLVED_VAR_FILTER, "");

//        // 2. 清理未解析的变量：将值中包含 $variable 或 ${variable} 占位符的部分替换为 .*
//        //    如 province="$province" → province=".*"，保留标签过滤器但匹配任意值
//        //    替换 ${var} 格式的占位符为 .*
//        resolved = resolved.replaceAll("\\$\\{[a-zA-Z_][a-zA-Z0-9_]*\\}", ".*");
//        //    替换 $var 格式的占位符为 .*（确保只替换完整变量名）
//        resolved = resolved.replaceAll("\\$[a-zA-Z_][a-zA-Z0-9_]*(?![a-zA-Z0-9_])", ".*");

        // 3. 清理花括号中的残留分隔符
        resolved = resolved.replaceAll("\\{\\s*,", "{");
        resolved = resolved.replaceAll(",\\s*\\}", "}");
        //    若花括号内为空则移除整个花括号
        resolved = resolved.replaceAll("\\{\\s*\\}", "");

        return resolved;
    }

    /**
     * 替换查询结果中的指标名称、标签名称，并将value/values转换为VictoriaMetrics JSON行格式
     * <p>
     * 对 PrometheusResultVO 中的每条时序数据执行以下转换：
     * <ol>
     *   <li>指标名称替换：如果 hqMetricCode 非空，将 __name__ 标签的值替换为 hqMetricCode；
     *       如果 hqMetricCode 为空但数据中有 __name__，则保留原值；
     *       如果数据中没有 __name__ 但 hqMetricCode 非空，则添加 __name__ 标签</li>
     *   <li>标签名称替换：根据 labelNameMap 将原始标签key替换为中文显示名，
     *       不在映射表中的标签保持不变</li>
     *   <li>数据格式转换：将Prometheus格式的value/values转换为VictoriaMetrics JSON行格式
     *       <ul>
     *         <li>即时查询 value=[timestamp_seconds, "value_string"] → values=[double], timestamps=[millis]</li>
     *         <li>区间查询 values=[[ts, "val"],...] → values=[double,...], timestamps=[millis,...]</li>
     *       </ul>
     *   </li>
     * </ol>
     *
     * @param resultVO     原始Prometheus查询结果
     * @param hqMetricCode 总部指标编码（可为空）
     * @param labelNameMap 标签名称映射（可为空）
     * @return 替换并转换后的查询结果（VictoriaMetrics JSON行格式）
     */
    public PrometheusResultVO transformResult(PrometheusResultVO resultVO, String hqMetricCode,
                                              Map<String, String> labelNameMap) {
        if (resultVO == null || resultVO.getResult() == null) {
            return resultVO;
        }

        List<Map<String, Object>> transformedResults = new ArrayList<>();
        for (Map<String, Object> item : resultVO.getResult()) {
            Map<String, Object> transformedItem = new LinkedHashMap<>();

            // 1. 处理metric标签集：替换指标名称和标签名称
            @SuppressWarnings("unchecked")
            Map<String, Object> metric = (Map<String, Object>) item.get("metric");
            if (metric != null) {
                Map<String, Object> transformedMetric = transformMetricLabels(metric, hqMetricCode, labelNameMap);
                transformedItem.put("metric", transformedMetric);
            } else {
                transformedItem.put("metric", null);
            }

            // 2. 转换value/values为VictoriaMetrics JSON行格式（values + timestamps）
            // 即时查询：value = [timestamp_seconds, "value_string"] → values=[double], timestamps=[millis]
            Object valueObj = item.get("value");
            if (valueObj != null) {
                List<?> pair = asList(valueObj);
                if (pair.size() >= 2) {
                    double val = parseDoubleValue(pair.get(1));
                    long timestamp = parseLongTimestamp(pair.get(0));
                    // VictoriaMetrics要求毫秒级时间戳，Prometheus返回秒级
                    transformedItem.put("values", new double[]{val});
                    transformedItem.put("timestamps", new long[]{timestamp * 1000});
                }
            }

            // 区间查询：values = [[timestamp, "value"], ...] → values=[double,...], timestamps=[millis,...]
            Object valuesObj = item.get("values");
            if (valuesObj != null) {
                List<?> valueList = asList(valuesObj);
                if (!valueList.isEmpty()) {
                    double[] values = new double[valueList.size()];
                    long[] timestamps = new long[valueList.size()];
                    for (int i = 0; i < valueList.size(); i++) {
                        List<?> pair = asList(valueList.get(i));
                        if (pair.size() >= 2) {
                            values[i] = parseDoubleValue(pair.get(1));
                            // Prometheus返回秒级时间戳，VictoriaMetrics要求毫秒级
                            timestamps[i] = parseLongTimestamp(pair.get(0)) * 1000;
                        }
                    }
                    transformedItem.put("values", values);
                    transformedItem.put("timestamps", timestamps);
                }
            }

            transformedResults.add(transformedItem);
        }

        return PrometheusResultVO.builder()
                .status(resultVO.getStatus())
                .resultType(resultVO.getResultType())
                .result(transformedResults)
                .build();
    }

    /**
     * 替换单个metric标签集中的指标名称和标签名称
     * <p>
     * 处理逻辑：
     * <ul>
     *   <li>指标名称替换：
     *     <ul>
     *       <li>数据中有 __name__ 且 hqMetricCode 非空 → 替换 __name__ 的值为 hqMetricCode</li>
     *       <li>数据中有 __name__ 且 hqMetricCode 为空 → 保留原始 __name__ 值</li>
     *       <li>数据中没有 __name__ 且 hqMetricCode 非空 → 添加 __name__ = hqMetricCode</li>
     *       <li>数据中没有 __name__ 且 hqMetricCode 为空 → 不做处理</li>
     *     </ul>
     *   </li>
     *   <li>标签名称替换：遍历 labelNameMap，将匹配到的原始标签key替换为中文显示名</li>
     * </ul>
     *
     * @param metric       原始metric标签集
     * @param hqMetricCode 总部指标编码
     * @param labelNameMap 标签名称映射
     * @return 替换后的metric标签集
     */
    private Map<String, Object> transformMetricLabels(Map<String, Object> metric,
                                                      String hqMetricCode,
                                                      Map<String, String> labelNameMap) {
        Map<String, Object> transformed = new LinkedHashMap<>(metric);

        // 1. 指标名称替换/添加
        if (hqMetricCode != null && !hqMetricCode.trim().isEmpty()) {
            // hqMetricCode非空时，替换或添加 __name__ 标签
            transformed.put("__name__", hqMetricCode);
        }
        // hqMetricCode为空时，保留原始 __name__ 值，不做处理

        // 2. 标签名称替换
        if (labelNameMap != null && !labelNameMap.isEmpty()) {
            for (Map.Entry<String, String> entry : labelNameMap.entrySet()) {
                String originalKey = entry.getKey();    // 原始标签名，如 "instance"
                String displayKey = entry.getValue();    // 中文显示名，如 "实例"

                // 如果metric中存在该原始标签key，则替换为新key
                if (transformed.containsKey(originalKey)) {
                    Object value = transformed.remove(originalKey);
                    transformed.put(displayKey, value);
                }
            }
        }

        return transformed;
    }

    /**
     * 将已转换的PrometheusResultVO序列化为VictoriaMetrics JSON行格式
     * <p>
     * 输入数据应已通过 {@link #transformResult} 完成指标名称、标签名称和数据格式的转换，
     * 每条时序数据已包含 metric、values、timestamps 字段，符合VictoriaMetrics JSON行格式。
     * <p>
     * 遵循VictoriaMetrics官方文档定义的JSON行格式，每行一个JSON对象：
     * <pre>
     * {"metric":{"__name__":"HQ_MEM_SWAP","实例":"10.0.0.1:8080"},"values":[0,1.5],"timestamps":[1549891472010,1549891487724]}
     * </pre>
     *
     * @param resultVO 已转换的Prometheus查询结果（指标名称、标签名称和数据格式均已转换）
     * @return JSON行格式字符串，多行以换行符分隔；无数据时返回空字符串
     */
    public String convertToVictoriaMetricsJson(PrometheusResultVO resultVO) {
        if (resultVO == null || resultVO.getResult() == null || resultVO.getResult().isEmpty()) {
            return "";
        }

        StringBuilder jsonLines = new StringBuilder();
        for (Map<String, Object> item : resultVO.getResult()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> metric = (Map<String, Object>) item.get("metric");
            if (metric == null || metric.isEmpty()) {
                continue;
            }

            // 数据已经是VictoriaMetrics JSON行格式（metric + values + timestamps），直接序列化
            String line = JSON.toJSONString(item);
            if (jsonLines.length() > 0) {
                jsonLines.append("\n");
            }
            jsonLines.append(line);
        }

        return jsonLines.toString();
    }

    // ==================== 私有辅助方法 ====================

    /**
     * 查询指标库配置（使用MyBatis-Plus方式）
     *
     * @param metricName 指标英文名称
     * @param regionCode 网省编码
     * @return 指标配置，不存在时返回null
     */
    private PromMetricLib queryPromMetricLib(String metricName, String regionCode) {
        PromMetricLib query = new PromMetricLib();
        query.setStatus(DashboardConstant.ENABLE);
        query.setMetricName(metricName);
        query.setRegion(regionCode);
        return promMetricLibService.getOne(query);
    }

    /**
     * 构建空的查询结果（status=success, resultType=vector, result=空列表）
     */
    private PrometheusResultVO buildEmptyResult() {
        return PrometheusResultVO.builder()
                .status(DashboardConstant.SUCCESS)
                .resultType("vector")
                .result(Collections.emptyList())
                .build();
    }

    /**
     * 即时查询单个实体指标并转换（默认从Prometheus查询）
     *
     * @param entity     指标库实体
     * @param time       查询时间戳（可选）
     * @param regionCode 网省编码（用于日志）
     * @param variables  PromQL变量映射（可为空）
     * @return 转换后的查询结果，查询无数据时返回null
     */
    public PrometheusResultVO queryAndTransformEntity(PromMetricLibEntity entity, String time,
                                                      String regionCode, Map<String, String> variables) {
        return queryAndTransformEntity(entity, time, regionCode, variables, false);
    }

    /**
     * 即时查询单个实体指标并转换（可选数据源）
     * <p>
     * 完整流程：替换PromQL变量→查询（Prometheus或VictoriaMetrics）→替换指标名/标签名
     *
     * @param entity               指标库实体
     * @param time                 查询时间戳（可选）
     * @param regionCode           网省编码（用于日志）
     * @param variables            PromQL变量映射（可为空）
     * @param useVictoriaMetrics   true-查询VictoriaMetrics，false-查询Prometheus
     * @return 转换后的查询结果，查询无数据时返回null
     */
    public PrometheusResultVO queryAndTransformEntity(PromMetricLibEntity entity, String time,
                                                      String regionCode, Map<String, String> variables,
                                                      boolean useVictoriaMetrics) {
        String resolvedPromql = resolvePromqlVariables(entity.getPromql(), variables);
        log.info("Resolved PromQL: metricName={}, original={}, resolved={}, source={}",
                entity.getMetricName(), entity.getPromql(), resolvedPromql,
                useVictoriaMetrics ? "VictoriaMetrics" : "Prometheus");

        PrometheusQueryVO queryVO = PrometheusQueryVO.builder()
                .query(resolvedPromql).time(time).build();
        // 根据参数选择数据源
        PrometheusResultVO resultVO = useVictoriaMetrics
                ? prometheusRepository.queryVictoriaMetrics(queryVO)
                : prometheusRepository.query(queryVO);
        if (resultVO == null || !DashboardConstant.SUCCESS.equals(resultVO.getStatus())
                || resultVO.getResult() == null || resultVO.getResult().isEmpty()) {
            log.warn("Query failed or no data, metricName={}, region={}", entity.getMetricName(), regionCode);
            return null;
        }
        log.info("Query success, metricName={}, region={}, time={}, data={}", entity.getMetricName(), regionCode, time, resultVO);
        return transformResult(resultVO, entity.getHqMetricCode(), entity.getLabelNameMap());
    }

    /**
     * 区间查询单个实体指标并转换（默认从Prometheus查询）
     * <p>
     * 接受已加载的实体，不访问数据库，可在多线程中安全调用。
     *
     * @param entity     指标库实体
     * @param regionCode 网省编码（用于日志）
     * @param start      开始时间
     * @param end        结束时间
     * @param step       步长
     * @param variables  PromQL变量映射（可为空）
     * @return 转换后的查询结果，查询无数据时返回null
     */
    public PrometheusResultVO rangeQueryAndTransformEntity(PromMetricLibEntity entity, String regionCode,
                                                           String start, String end, String step,
                                                           Map<String, String> variables) {
        return rangeQueryAndTransformEntity(entity, regionCode, start, end, step, variables, false);
    }

    /**
     * 区间查询单个实体指标并转换（可选数据源）
     * <p>
     * 完整流程：替换PromQL变量→区间查询（Prometheus或VictoriaMetrics）→替换指标名/标签名。
     * 接受已加载的实体，不访问数据库，可在多线程中安全调用。
     *
     * @param entity               指标库实体
     * @param regionCode           网省编码（用于日志）
     * @param start                开始时间
     * @param end                  结束时间
     * @param step                 步长
     * @param variables            PromQL变量映射（可为空）
     * @param useVictoriaMetrics   true-查询VictoriaMetrics，false-查询Prometheus
     * @return 转换后的查询结果，查询无数据时返回null
     */
    public PrometheusResultVO rangeQueryAndTransformEntity(PromMetricLibEntity entity, String regionCode,
                                                            String start, String end, String step,
                                                            Map<String, String> variables,
                                                            boolean useVictoriaMetrics) {
        String resolvedPromql = resolvePromqlVariables(entity.getPromql(), variables);
        log.info("Resolved PromQL: metricName={}, original={}, resolved={}, source={}",
                entity.getMetricName(), entity.getPromql(), resolvedPromql,
                useVictoriaMetrics ? "VictoriaMetrics" : "Prometheus");

        PrometheusRangeQueryVO rangeQueryVO = PrometheusRangeQueryVO.builder()
                .query(resolvedPromql).start(start).end(end).step(step).build();
        // 根据参数选择数据源
        PrometheusResultVO resultVO = useVictoriaMetrics
                ? prometheusRepository.queryRangeVictoriaMetrics(rangeQueryVO)
                : prometheusRepository.queryRange(rangeQueryVO);
        if (resultVO == null || !DashboardConstant.SUCCESS.equals(resultVO.getStatus())) {
            log.warn("Range query failed, metricName={}, region={}", entity.getMetricName(), regionCode);
            return null;
        }

        return transformResult(resultVO, entity.getHqMetricCode(), entity.getLabelNameMap());
    }

    /**
     * 判断 Prometheus 查询结果是否有效（状态成功且含数据）
     */
    private boolean isValidQueryResult(PrometheusResultVO vo) {
        return vo != null
                && DashboardConstant.SUCCESS.equals(vo.getStatus())
                && vo.getResult() != null
                && !vo.getResult().isEmpty();
    }

    /**
     * 即时查询并转换：优先 Prometheus，无数据时回退 VictoriaMetrics
     */
    private PrometheusResultVO executeInstantQueryAndTransform(PromMetricLibEntity entity,
                                                                 String time,
                                                                 Map<String, String> variables) {
        String region = entity.getRegion();
        PrometheusResultVO result = queryAndTransformEntity(entity, time, region, variables, false);
        if (isValidQueryResult(result)) {
            return result;
        }
        result = queryAndTransformEntity(entity, time, region, variables, false);
        return isValidQueryResult(result) ? result : null;
    }

    /**
     * 区间查询并转换：优先 Prometheus，无数据时回退 VictoriaMetrics
     */
    private PrometheusResultVO executeRangeQueryAndTransform(PromMetricLibEntity entity,
                                                              String start, String end, String step,
                                                              Map<String, String> variables) {
        String region = entity.getRegion();
        PrometheusResultVO result = rangeQueryAndTransformEntity(
                entity, region, start, end, step, variables, false);
        if (isValidQueryResult(result)) {
            return result;
        }
        result = rangeQueryAndTransformEntity(
                entity, region, start, end, step, variables, true);
        return isValidQueryResult(result) ? result : null;
    }

    /**
     * 批量即时查询并转换（公共批量逻辑）
     * <p>
     * 查询该区域所有启用指标，逐个执行即时查询+转换，
     * 返回包含所有结果和统计信息的 BatchQueryResult。
     *
     * @param regionCode 网省编码
     * @param time       查询时间戳（可选）
     * @param variables  PromQL变量映射（可为空）
     * @return 批量查询结果，无启用指标时 total=0
     */
    private BatchQueryResult batchQueryAndTransform(String regionCode, String time,
                                                    Map<String, String> variables) {
        List<PromMetricLibEntity> entities = promMetricLibRepository.queryEnabledByRegion(regionCode);
        if (entities == null || entities.isEmpty()) {
            log.warn("No enabled metrics found for region={}", regionCode);
            return new BatchQueryResult(Collections.emptyList(), 0, 0, 0);
        }

        List<Map<String, Object>> allResults = new ArrayList<>();
        int successCount = 0;
        int failCount = 0;

        for (PromMetricLibEntity entity : entities) {
            try {
                PrometheusResultVO transformedVO = queryAndTransformEntity(entity, time, regionCode, variables);
                if (transformedVO != null && transformedVO.getResult() != null) {
                    allResults.addAll(transformedVO.getResult());
                    successCount++;
                } else {
                    failCount++;
                }
            } catch (Exception e) {
                log.error("Query metric failed, metricName={}, region={}", entity.getMetricName(), regionCode, e);
                failCount++;
            }
        }

        log.info("Batch query completed, region={}, total={}, success={}, fail={}"
,
                regionCode, entities.size(), successCount, failCount);
        return new BatchQueryResult(allResults, successCount, failCount, entities.size());
    }

    /**
     * 区间查询单个实体指标→转换→推送（核心推送方法）
     * <p>
     * 完整流程：区间查询+转换→拼接JSON→推送
     *
     * @param entity    指标库实体
     * @param start     开始时间
     * @param end       结束时间
     * @param step      步长
     * @param variables PromQL变量映射（可为空）
     * @return true-推送成功，false-推送失败
     */
    private boolean pushEntityToVictoriaMetrics(PromMetricLibEntity entity, String start, String end, String step,
                                                 Map<String, String> variables) {
        PrometheusResultVO transformedVO = rangeQueryAndTransformEntity(
                entity, entity.getRegion(), start, end, step, variables);
        if (transformedVO == null || transformedVO.getResult() == null || transformedVO.getResult().isEmpty()) {
            log.warn("No data after transform, metricName={}, region={}", entity.getMetricName(), entity.getRegion());
            return false;
        }
        String jsonLines = convertToVictoriaMetricsJson(transformedVO);
        if (jsonLines == null || jsonLines.trim().isEmpty()) {
            log.warn("JSON conversion result is empty, metricName={}, region={}", entity.getMetricName(), entity.getRegion());
            return false;
        }
        log.info("Pushing metric to VictoriaMetrics, metricName={}, region={}, hqMetricCode={}"
,
                entity.getMetricName(), entity.getRegion(), entity.getHqMetricCode());
        return victoriaMetricsRepository.pushJsonData(jsonLines);
    }

    /**
     * 批量查询结果载体
     * <p>
     * 封装 batchQueryAndTransform 的返回结果，包含合并后的数据列表和统计信息。
     */
    private static class BatchQueryResult {
        /** 合并后的所有指标查询结果 */
        final List<Map<String, Object>> allResults;
        /** 查询成功数 */
        final int successCount;
        /** 查询失败数 */
        final int failCount;
        /** 总指标数 */
        final int total;

        BatchQueryResult(List<Map<String, Object>> allResults, int successCount, int failCount, int total) {
            this.allResults = allResults;
            this.successCount = successCount;
            this.failCount = failCount;
            this.total = total;
        }

        /** 将结果合并为一个 PrometheusResultVO */
        PrometheusResultVO toMergedResult() {
            return PrometheusResultVO.builder()
                    .status(DashboardConstant.SUCCESS)
                    .resultType("vector")
                    .result(allResults)
                    .build();
        }
    }

    // ==================== 多指标省份聚合查询 ====================

    /**
     * 多指标VM查询任务结果载体
     */
    private static class MetricQueryTaskResult {
        final PromMetricLibEntity entity;
        final PrometheusResultVO transformedVO;
        final boolean success;

        MetricQueryTaskResult(PromMetricLibEntity entity, PrometheusResultVO transformedVO, boolean success) {
            this.entity = entity;
            this.transformedVO = transformedVO;
            this.success = success;
        }
    }

    public Map<String, PrometheusResultVO> queryMetricsByMetricName(
            List<ProvinceMetricsQueryVO> queryVOList, String region, String time) {
        // Step 1: 从DB匹配每个指标的配置
//        List<PromMetricLibEntity> entities = new ArrayList<>();
//        for (ProvinceMetricsQueryVO provinceMetricsQueryVO : queryVOList) {
//            String metricName = provinceMetricsQueryVO.getMetricName();
//            if (metricName == null || metricName.trim().isEmpty()) {
//                continue;
//            }
//            Map<String, String> variables = provinceMetricsQueryVO.getVariables();
//            PromMetricLibEntity entity = promMetricLibRepository.queryByRegionAndMetricName(region, metricName);
//            if (entity == null) {
//                log.warn("Metric config not found, metricName={}, region={}", metricName, region);
//                continue;
//            }
//            entity.setVariables(variables);
//            entities.add(entity);
//        }
//        if (entities.isEmpty()) {
//            log.warn("No metric config found for any of the requested metrics, region={}", region);
//            return Collections.emptyMap();
//        }

        List<PromMetricLibEntity> entities = resolveMetricEntities(queryVOList, region);
        if (entities.isEmpty()) {
            return Collections.emptyMap();
        }
        // Step 2: 多线程并发查询（Prometheus 优先，VM 回退）
        List<CompletableFuture<MetricQueryTaskResult>> futureList = new ArrayList<>();
        for (PromMetricLibEntity entity : entities) {
            futureList.add(asyncInstantQueryAndTransform(entity, time, entity.getVariables()));
        }

        // Step 3: 等待全部完成，过滤成功结果
        List<MetricQueryTaskResult> taskResults = joinSuccessfulTaskResults(futureList);

        if (taskResults.isEmpty()) {
            log.warn("All metric queries returned no data, region={}", region);
            return Collections.emptyMap();
        }

        Map<String, PrometheusResultVO>  prometheusResultVOMap = new HashMap<>();
        taskResults.forEach(taskResult -> {
            prometheusResultVOMap.put(taskResult.entity.getMetricName(),taskResult.transformedVO);
        });
        return prometheusResultVOMap;
    }

    public List<ProvinceMetricResultVO> queryMetricsByProvinceGrouped(
            List<ProvinceMetricsQueryVO> queryVOList, String region, String dataSourceCode, String time,  String range,
            String rangeStart, String rangeEnd) {

        // Step 1: 批量查询DB并关联 variables
        List<PromMetricLibEntity> entities = resolveMetricEntities(queryVOList, region);
        if (entities.isEmpty()) {
            return Collections.emptyList();
        }

        // Step 2: 多线程并发查询（Prometheus 优先，VM 回退）
        List<CompletableFuture<MetricQueryTaskResult>> futureList = new ArrayList<>();
        for (PromMetricLibEntity entity : entities) {
            Map<String, String> variables = entity.getVariables();
            if (variables != null && StringUtils.isNotBlank(dataSourceCode)) {
                variables.put("sourcePrometheus", dataSourceCode);
            }
            if(StringUtils.isNotBlank(range)) {
                variables.put("range", range);
            }
            if(StringUtils.isNotBlank(rangeStart)) {
                variables.put("rangeStart", rangeStart);
            }
            if(StringUtils.isNotBlank(rangeEnd)) {
                variables.put("rangeEnd", rangeEnd);
            }
            futureList.add(asyncInstantQueryAndTransform(entity, time, variables));
        }

        // Step 3: 等待全部完成，过滤成功结果
        List<MetricQueryTaskResult> taskResults = joinSuccessfulTaskResults(futureList);

        if (taskResults.isEmpty()) {
            log.warn("All metric queries returned no data, region={}", region);
            return Collections.emptyList();
        }

        // Step 4: 按省份分组，同一省份下同一指标的多条数据求和
        Map<String, List<ProvinceMetricDataVO>> provinceToMetrics = new LinkedHashMap<>();
        for (MetricQueryTaskResult taskResult : taskResults) {
            aggregateInstantResultsByProvince(taskResult, region, provinceToMetrics);
        }

        // Step 5: 批量解析省份名称（sum 模式使用 region 编码，由 prom_region 表映射中文名）
        Map<String, String> provinceNameMap = resolveProvinceNames(provinceToMetrics.keySet());

        // Step 6: 组装结果
        List<ProvinceMetricResultVO> result = new ArrayList<>();
        for (Map.Entry<String, List<ProvinceMetricDataVO>> entry : provinceToMetrics.entrySet()) {
            result.add(ProvinceMetricResultVO.builder()
                    .provinceCode(entry.getKey())
                    .provinceName(provinceNameMap.getOrDefault(entry.getKey(), entry.getKey()))
                    .dataSourceCode(dataSourceCode)
                    .metrics(entry.getValue())
                    .build());
        }
        return result;
    }

    /**
     * 根据多个指标名区间查询 Prometheus/VM 并按省份聚合返回
     * <p>
     * 与 {@link #queryMetricsByProvinceGrouped} 逻辑类似，区别在于使用区间查询（range query），
     * 返回每个省份-指标组合的完整时间序列数据（values + timestamps 数组），而非单个采样点。
     * <p>
     * 完整流程：
     * <ol>
     *   <li>遍历 metricNames，从 prom_metric_lib 表匹配每个指标的 PromQL 配置</li>
     *   <li>使用 CompletableFuture 多线程并发区间查询（Prometheus 优先，VM 回退）</li>
     *   <li>等待所有任务完成，过滤失败任务</li>
     *   <li>遍历每个指标的结果行，按省份标签分组聚合</li>
     *   <li>通过 prom_region 表将 provinceCode 解析为 provinceName</li>
     *   <li>组装 List&lt;ProvinceRangeMetricsResultVO&gt; 返回</li>
     * </ol>
     *
     * @param queryVOList 指标查询列表
     * @param region      网省编码
     * @param start       开始时间戳（秒）
     * @param end         结束时间戳（秒）
     * @param step        步长，如 "1h"、"5m"
     * @param dataSourceCode        数据来源
     * @return 按省份分组的区间指标数据列表
     */
    public List<ProvinceRangeMetricsResultVO> queryRangeMetricsByProvinceGrouped(
            List<ProvinceMetricsQueryVO> queryVOList, String region,
            String range, String rangeStart, String rangeEnd, String start, String end, String step, String dataSourceCode) {

        if (queryVOList == null || queryVOList.isEmpty()) {
            return Collections.emptyList();
        }

        // Step 1: 批量查询DB并关联 variables
        List<PromMetricLibEntity> entities = resolveMetricEntities(queryVOList, region);
        if (entities.isEmpty()) {
            return Collections.emptyList();
        }

        // Step 2: 多线程并发区间查询（Prometheus 优先，VM 回退）
        List<CompletableFuture<MetricQueryTaskResult>> futureList = new ArrayList<>();
        for (PromMetricLibEntity entity : entities) {
            Map<String, String> variables = entity.getVariables();
            if (variables != null && StringUtils.isNotBlank(dataSourceCode)) {
                variables.put("sourcePrometheus", dataSourceCode);
            }
            if(StringUtils.isNotBlank(range)) {
                variables.put("range", range);
            }
            if(StringUtils.isNotBlank(rangeStart)) {
                variables.put("rangeStart", rangeStart);
            }
            if(StringUtils.isNotBlank(rangeEnd)) {
                variables.put("rangeEnd", rangeEnd);
            }
            entity.setVariables(variables);
            futureList.add(asyncRangeQueryAndTransform(entity, start, end, step));
        }

        // Step 3: 等待全部完成，过滤成功结果
        List<MetricQueryTaskResult> taskResults = joinSuccessfulTaskResults(futureList);

        if (taskResults.isEmpty()) {
            log.warn("All metric range queries returned no data, region={}", region);
            return Collections.emptyList();
        }

        // Step 4: 按省份分组聚合（保留完整 values/timestamps 数组）
        Map<String, List<ProvinceMetricRangeDataVO>> provinceToMetrics = new LinkedHashMap<>();
        for (MetricQueryTaskResult taskResult : taskResults) {
            aggregateRangeResultsByProvince(taskResult, region, provinceToMetrics);
        }

        // Step 5: 批量解析省份名称
        Map<String, String> provinceNameMap = resolveProvinceNames(provinceToMetrics.keySet());

        // Step 6: 组装结果
        List<ProvinceRangeMetricsResultVO> result = new ArrayList<>();
        for (Map.Entry<String, List<ProvinceMetricRangeDataVO>> entry : provinceToMetrics.entrySet()) {
            result.add(ProvinceRangeMetricsResultVO.builder()
                    .provinceCode(entry.getKey())
                    .provinceName(provinceNameMap.getOrDefault(entry.getKey(), entry.getKey()))
                    .dataSourceCode(dataSourceCode)
                    .metrics(entry.getValue())
                    .build());
        }
        return result;
    }

    /**
     * 等待并发查询任务完成并返回成功结果
     */
    private List<MetricQueryTaskResult> joinSuccessfulTaskResults(
            List<CompletableFuture<MetricQueryTaskResult>> futureList) {
        return CompletableFuture
                .allOf(futureList.toArray(new CompletableFuture[0]))
                .thenApply(v -> futureList.stream()
                        .map(CompletableFuture::join)
                        .filter(Objects::nonNull)
                        .filter(r -> r.success && r.transformedVO != null
                                && r.transformedVO.getResult() != null)
                        .collect(Collectors.toList()))
                .join();
    }

    /**
     * 异步区间查询并转换（Prometheus 优先，VM 回退）
     *
     * @see #executeRangeQueryAndTransform
     */
    private CompletableFuture<MetricQueryTaskResult> asyncRangeQueryAndTransform(
            PromMetricLibEntity entity, String start, String end, String step) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                PrometheusResultVO transformed = executeRangeQueryAndTransform(
                        entity, start, end, step, entity.getVariables());
                if (transformed == null) {
                    log.warn("Range query returned no data, metricName={}, region={}",
                            entity.getMetricName(), entity.getRegion());
                    return new MetricQueryTaskResult(entity, null, false);
                }
                return new MetricQueryTaskResult(entity, transformed, true);
            } catch (Exception e) {
                log.error("Async range query failed, metricName={}, region={}",
                        entity.getMetricName(), entity.getRegion(), e);
                return new MetricQueryTaskResult(entity, null, false);
            }
        }, collectPool);
    }

    /**
     * 异步即时查询并转换（Prometheus 优先，VM 回退）
     *
     * @see #executeInstantQueryAndTransform
     */
    private CompletableFuture<MetricQueryTaskResult> asyncInstantQueryAndTransform(
            PromMetricLibEntity entity, String time, Map<String, String> variables) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                PrometheusResultVO transformed = executeInstantQueryAndTransform(entity, time, variables);
                if (transformed == null) {
                    log.warn("Instant query returned no data, metricName={}, region={}",
                            entity.getMetricName(), entity.getRegion());
                    return new MetricQueryTaskResult(entity, null, false);
                }
                return new MetricQueryTaskResult(entity, transformed, true);
            } catch (Exception e) {
                log.error("Async instant query failed, metricName={}, region={}",
                        entity.getMetricName(), entity.getRegion(), e);
                return new MetricQueryTaskResult(entity, null, false);
            }
        }, collectPool);
    }

    /**
     * 批量查询指标配置并关联 variables
     * <p>
     * 从请求中收集有效指标名，一次批量查询数据库获取 PromQL 等配置，
     * 将每个 queryVO 的 variables 关联到对应的 entity。
     * 未匹配到的指标名会打 warn 日志。
     *
     * @param queryVOList 用户请求的指标列表（含 metricName + variables）
     * @param region      网省编码
     * @return 已关联 variables 的指标配置实体列表，无匹配时返回空列表
     */
    private List<PromMetricLibEntity> resolveMetricEntities(
            List<ProvinceMetricsQueryVO> queryVOList, String region) {

        // Step 1: 收集有效指标名，建立 metricName → variables 映射
        Map<String, Map<String, String>> metricVariablesMap = new LinkedHashMap<>();
        for (ProvinceMetricsQueryVO queryVO : queryVOList) {
            String metricName = queryVO.getMetricName();
            if (metricName == null || metricName.trim().isEmpty()) {
                continue;
            }
            metricVariablesMap.put(metricName.trim(), queryVO.getVariables());
        }
        if (metricVariablesMap.isEmpty()) {
            return Collections.emptyList();
        }

        // Step 2: 批量查询DB
        List<String> metricNames = new ArrayList<>(metricVariablesMap.keySet());
        List<PromMetricLibEntity> entities = promMetricLibRepository.queryByRegionAndMetricNames(region, metricNames);

        // 未匹配到的指标打warn日志
        Set<String> foundNames = entities.stream().map(PromMetricLibEntity::getMetricName).collect(Collectors.toSet());
        for (String name : metricNames) {
            if (!foundNames.contains(name)) {
                log.warn("Metric config not found, metricName={}, region={}", name, region);
            }
        }
        if (entities.isEmpty()) {
            log.warn("No metric config found for any of the requested metrics, region={}", region);
            return Collections.emptyList();
        }

        // Step 3: 关联 variables
        for (PromMetricLibEntity entity : entities) {
            entity.setVariables(metricVariablesMap.get(entity.getMetricName()));
        }
        return entities;
    }

    /**
     * 即时查询结果按省份聚合（同一省份同一指标多条时求和）
     */
    private void aggregateInstantResultsByProvince(MetricQueryTaskResult taskResult, String queryRegion,
                                                   Map<String, List<ProvinceMetricDataVO>> provinceToMetrics) {
        PromMetricLibEntity entity = taskResult.entity;
        Map<String, Double> provinceSums = new LinkedHashMap<>();
        Map<String, Long> provinceTimestamps = new LinkedHashMap<>();

        for (Map<String, Object> resultItem : taskResult.transformedVO.getResult()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> metric = (Map<String, Object>) resultItem.get("metric");
            String provinceCode = resolveProvinceGroupKey(metric, entity, queryRegion);
            if (provinceCode == null) {
                log.debug("Skip result item without province group key, metricName={}, labels={}",
                        entity.getMetricName(), metric);
                continue;
            }
            double[] values = (double[]) resultItem.get("values");
            if (values != null && values.length > 0) {
                provinceSums.merge(provinceCode, values[0], Double::sum);
            }
            long[] timestamps = (long[]) resultItem.get("timestamps");
            if (timestamps != null && timestamps.length > 0) {
                provinceTimestamps.merge(provinceCode, timestamps[0], Math::max);
            }
        }

        for (Map.Entry<String, Double> entry : provinceSums.entrySet()) {
            String provinceCode = entry.getKey();
            ProvinceMetricDataVO dataVO = ProvinceMetricDataVO.builder()
                    .hqMetricCode(entity.getHqMetricCode())
                    .metricChnName(entity.getMetricChnName())
                    .unit(entity.getUnit())
                    .value(entry.getValue())
                    .timestamp(provinceTimestamps.getOrDefault(provinceCode, 0L))
                    .labels(new LinkedHashMap<>())
                    .build();
            provinceToMetrics.computeIfAbsent(provinceCode, k -> new ArrayList<>()).add(dataVO);
        }
    }

    /**
     * 区间查询结果按省份聚合（保留完整时序）
     */
    private void aggregateRangeResultsByProvince(MetricQueryTaskResult taskResult, String queryRegion,
                                                 Map<String, List<ProvinceMetricRangeDataVO>> provinceToMetrics) {
        PromMetricLibEntity entity = taskResult.entity;
        for (Map<String, Object> resultItem : taskResult.transformedVO.getResult()) {
            @SuppressWarnings("unchecked")
            Map<String, Object> metric = (Map<String, Object>) resultItem.get("metric");
            String provinceCode = resolveProvinceGroupKey(metric, entity, queryRegion);
            if (provinceCode == null) {
                continue;
            }

            double[] values = (double[]) resultItem.get("values");
            long[] timestamps = (long[]) resultItem.get("timestamps");

            String provinceLabelKey = getProvinceLabelKey(entity.getLabelNameMap());
            Map<String, Object> labelMap = metric != null ? new LinkedHashMap<>(metric) : new LinkedHashMap<>();
            labelMap.remove("__name__");
            labelMap.remove(provinceLabelKey);

            ProvinceMetricRangeDataVO dataVO = ProvinceMetricRangeDataVO.builder()
                    .hqMetricCode(entity.getHqMetricCode())
                    .metricChnName(entity.getMetricChnName())
                    .unit(entity.getUnit())
                    .values(values != null ? values : new double[0])
                    .timestamps(timestamps != null ? timestamps : new long[0])
                    .labels(labelMap)
                    .build();
            provinceToMetrics.computeIfAbsent(provinceCode, k -> new ArrayList<>()).add(dataVO);
        }
    }

    /**
     * 解析省份分组键：优先从 metric 标签提取，全网指标回退为 {@link DashboardConstant#ALL_PROVINCE}。
     */
    private String resolveProvinceGroupKey(Map<String, Object> metric, PromMetricLibEntity entity, String queryRegion) {
        String provinceCode = extractProvinceCode(metric, entity.getLabelNameMap());
        if (provinceCode != null && !provinceCode.isEmpty()) {
            return provinceCode;
        }
        if (isNetworkWideScope(entity, queryRegion)) {
            return DashboardConstant.ALL_PROVINCE;
        }
        return null;
    }

    private boolean isNetworkWideScope(PromMetricLibEntity entity, String queryRegion) {
        if (entity != null && isAllRegionCode(entity.getRegion())) {
            return true;
        }
        return isAllRegionCode(queryRegion);
    }

    private boolean isAllRegionCode(String region) {
        return region != null
                && ("all".equalsIgnoreCase(region) || DashboardConstant.ALL_PROVINCE.equals(region));
    }

    /**
     * 从metric标签集中提取省份编码
     * <p>
     * 依次尝试 province / provinceCode / region 标签（含 labelNameMap 映射后的 key）。
     *
     * @param metric       转换后的metric标签集
     * @param labelNameMap 标签名称映射表
     * @return 省份编码，未找到时返回null
     */
    private String extractProvinceCode(Map<String, Object> metric, Map<String, String> labelNameMap) {
        if (metric == null || metric.isEmpty()) {
            return null;
        }
        for (String logicalKey : PROVINCE_LABEL_KEYS) {
            String value = extractLabelValue(metric, labelNameMap, logicalKey);
            if (value != null && !value.isEmpty()) {
                return value;
            }
        }
        return null;
    }

    private static final String[] PROVINCE_LABEL_KEYS = {"province", "provinceCode", "region"};

    private String extractLabelValue(Map<String, Object> metric, Map<String, String> labelNameMap, String logicalKey) {
        if (labelNameMap != null) {
            String renamedKey = labelNameMap.get(logicalKey);
            if (renamedKey != null && metric.containsKey(renamedKey)) {
                Object value = metric.get(renamedKey);
                return value != null ? String.valueOf(value) : null;
            }
        }
        Object value = metric.get(logicalKey);
        return value != null ? String.valueOf(value) : null;
    }

    /**
     * 获取省份标签在当前labelNameMap下的实际key
     *
     * @param labelNameMap 标签名称映射表
     * @return 映射后的key或原始"province"
     */
    private String getProvinceLabelKey(Map<String, String> labelNameMap) {
        if (labelNameMap != null) {
            String renamedKey = labelNameMap.get("province");
            if (renamedKey != null) {
                return renamedKey;
            }
        }
        return "province";
    }

    /**
     * 批量解析省份编码→省份名称
     * <p>
     * 一次查询 prom_region 表获取所有省份名称，未匹配到的回退为使用编码本身。
     *
     * @param provinceCodes 省份编码集合
     * @return 编码→名称映射
     */
    private Map<String, String> resolveProvinceNames(Set<String> provinceCodes) {
        Map<String, String> result = new LinkedHashMap<>();

        // 过滤有效编码
        List<String> codes = provinceCodes.stream()
                .filter(c -> c != null && !c.isEmpty())
                .collect(Collectors.toList());
        if (codes.isEmpty()) {
            return result;
        }

        // 一次批量查询，替代 N 次 getOne
        List<PromRegion> regions = promRegionService.lambdaQuery()
                .in(PromRegion::getRegionCode, codes)
                .eq(PromRegion::getStatus, DashboardConstant.ENABLE)
                .list();

        // 构建 code→name 映射
        Map<String, String> dbMap = new HashMap<>();
        for (PromRegion region : regions) {
            if (region.getRegionName() != null) {
                dbMap.put(region.getRegionCode(), region.getRegionName());
            }
        }

        // 填充结果，未命中则回退
        for (String code : codes) {
            String name = dbMap.get(code);
            result.put(code, name != null ? name : code);
        }
        return result;
    }

    /**
     * 构建即时查询结果
     *
     * @param resultVO Prometheus查询结果
     * @param unit     指标单位
     * @return 采样结果，无数据时返回null
     */
    private MetricsResultVO buildInstantResult(PrometheusResultVO resultVO, String unit) {
        if (resultVO.getResult() == null || resultVO.getResult().isEmpty()) {
            return null;
        }
        Object value = resultVO.getResult().get(0).get("value");
        List<?> pair = asList(value);
        if (pair.size() < 2) {
            return null;
        }
        MetricsResultVO metricsResultVO = new MetricsResultVO();
        metricsResultVO.setTime(String.valueOf(pair.get(0)));
        metricsResultVO.setValue(String.valueOf(pair.get(1)));
        metricsResultVO.setUnit(unit);
        return metricsResultVO;
    }

    /**
     * 构建区间查询结果
     *
     * @param resultVO Prometheus查询结果
     * @param unit     指标单位
     * @return 采样结果列表
     */
    private List<MetricsResultVO> buildRangeResult(PrometheusResultVO resultVO, String unit) {
        if (resultVO.getResult() == null || resultVO.getResult().isEmpty()) {
            return Collections.emptyList();
        }
        Object values = resultVO.getResult().get(0).get("values");
        List<?> valueList = asList(values);
        List<MetricsResultVO> results = new ArrayList<>(valueList.size());
        for (Object item : valueList) {
            List<?> pair = asList(item);
            if (pair.size() < 2) {
                continue;
            }
            MetricsResultVO metricsResultVO = new MetricsResultVO();
            metricsResultVO.setTime(String.valueOf(pair.get(0)));
            metricsResultVO.setValue(String.valueOf(pair.get(1)));
            metricsResultVO.setUnit(unit);
            results.add(metricsResultVO);
        }
        return results;
    }

    /**
     * 将对象转换为List
     *
     * @param value 待转换的对象
     * @return List视图，非List时返回空列表
     */
    private List<?> asList(Object value) {
        if (value instanceof List) {
            return (List<?>) value;
        }
        return Collections.emptyList();
    }

    /**
     * 解析Prometheus采样值为double
     * <p>
     * Prometheus返回的采样值可能是字符串（如 "0.5"）或数字（如 0.5），
     * 此方法统一解析为double。解析失败时返回0.0。
     *
     * @param value Prometheus采样值
     * @return 解析后的double值
     */
    private double parseDoubleValue(Object value) {
        // 1. 空值直接返回默认0.0
        if (value == null) {
            return 0.0;
        }
        // 2. 数字类型分支（Java8 传统强转写法）
        if (value instanceof Number) {
            Number numberVal = (Number) value;
            double num = numberVal.doubleValue();
            // 过滤NaN、正负无穷，统一返回0
            return Double.isFinite(num) ? num : 0.0;
        }
        // 3. 字符串统一解析，先去除首尾空格
        String str = String.valueOf(value).trim();
        try {
            double parseNum = Double.parseDouble(str);
            // 只保留有限合法数字，NaN/Infinity归0
            return Double.isFinite(parseNum) ? parseNum : 0.0;
        } catch (NumberFormatException e) {
            // 非数字格式直接返回默认值
            return 0.0;
        }
    }

    /**
     * 解析Prometheus时间戳为long
     * <p>
     * Prometheus返回的时间戳可能是字符串或数字，此方法统一解析为long。
     * 支持科学计数法格式（如 "1.54989147201E9"）。
     *
     * @param value Prometheus时间戳
     * @return 解析后的long值（秒级）
     */
    private long parseLongTimestamp(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return new Double(String.valueOf(value)).longValue();
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /**
     * 模型调用明细
     * @param queryVOList
     * @param region
     * @return
     */
    public List<ModelInvocationDetailsVo> queryModelInvocationDetails(List<ProvinceMetricsQueryVO> queryVOList, String region,
                                                                      String start, String end, String step) {

        if (queryVOList == null || queryVOList.isEmpty()) {
            return Collections.emptyList();
        }

        // Step 1: 批量查询DB并关联 variables
        List<PromMetricLibEntity> entities = resolveMetricEntities(queryVOList, region);
        if (entities.isEmpty()) {
            return Collections.emptyList();
        }

        // Step 2: 多线程并发区间查询（Prometheus 优先，VM 回退）
        List<CompletableFuture<MetricQueryTaskResult>> futureList = new ArrayList<>();
        for (PromMetricLibEntity entity : entities) {
            futureList.add(asyncInstantQueryAndTransform(entity,currentTime(),entity.getVariables()));
        }

        // Step 3: 等待全部完成，过滤成功结果
        List<MetricQueryTaskResult> taskResults = joinSuccessfulTaskResults(futureList);
        Set<String> modelNames = extractModelNames(taskResults);
        if (modelNames.isEmpty()) {
            return Collections.emptyList();
        }
        // 保留 variables，供 Step 5 复用
        Map<String, String> variables = queryVOList.stream()
                .map(ProvinceMetricsQueryVO::getVariables)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(Collections.emptyMap());

        // Step 5：重建指标查询列表（不要 clear 后不填）
        List<ProvinceMetricsQueryVO> indicatorQueryList = buildModelIndicatorQueryList(variables);

        // 传入 modelNames，在 buildIndicatorQuery 内合并
        return buildIndicatorQuery(indicatorQueryList, region, modelNames, start, end, step);
    }

    /** 与 prom_metric_lib 中 metric_name 保持一致 */
    private static final String METRIC_VRAM = "all_model_invocation_details_vram_capacity";
    private static final String METRIC_INVOCATION = "all_model_invocation_detailes_total_invocation";
    private static final String METRIC_TOKEN = "all_model_invocation_detailes_total_token";
    // private static final String METRIC_INVOCATION_FAILED = "model_invocation_failed_by_model_name";

    private List<ProvinceMetricsQueryVO> buildModelIndicatorQueryList(Map<String, String> variables) {
        List<ProvinceMetricsQueryVO> list = new ArrayList<>();
        for (String metricName : Arrays.asList(
                METRIC_VRAM, METRIC_INVOCATION, METRIC_TOKEN)) {
            ProvinceMetricsQueryVO vo = new ProvinceMetricsQueryVO();
            vo.setMetricName(metricName);
            vo.setVariables(variables);
            list.add(vo);
        }
        return list;
    }

    private List<ModelInvocationDetailsVo> buildIndicatorQuery(
            List<ProvinceMetricsQueryVO> queryVOList,
            String region,
            Set<String> modelNames, String start, String end, String step) {

        List<PromMetricLibEntity> entities = resolveMetricEntities(queryVOList, region);
        if (entities.isEmpty()) {
            return Collections.emptyList();
        }

        List<CompletableFuture<MetricQueryTaskResult>> futureList = new ArrayList<>();
        for (PromMetricLibEntity entity : entities) {
            futureList.add(asyncRangeQueryAndTransform(entity, start, end, step));
        }

        List<MetricQueryTaskResult> taskResults = joinSuccessfulTaskResults(futureList);
        return mergeModelInvocationDetails(modelNames, taskResults);
    }

    private List<ModelInvocationDetailsVo> mergeModelInvocationDetails(
            Set<String> modelNames,
            List<MetricQueryTaskResult> taskResults) {

        Map<String, ModelInvocationDetailsVo> detailMap = new LinkedHashMap<>();
        for (String modelName : modelNames) {
            ModelInvocationDetailsVo vo = new ModelInvocationDetailsVo();
            vo.setModelName(modelName);
            vo.setVramCapacity("0");
            vo.setTotalInvocations("0");
            vo.setTotalTokens("0");
            vo.setErrorRateOfInvocations("0");
            detailMap.put(modelName, vo);
        }

        Map<String, Double> invocationMap = new HashMap<>();
        Map<String, Double> failedMap = new HashMap<>();

        for (MetricQueryTaskResult task : taskResults) {
            String metricName = task.entity.getMetricName();
            String modelNameLabelKey = resolveModelNameLabelKey(task.entity);

            for (Map<String, Object> item : task.transformedVO.getResult()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> metric = (Map<String, Object>) item.get("metric");
                if (metric == null) continue;

                String modelName = toStringVal(metric.get(modelNameLabelKey));
                if (modelName == null || modelName.isEmpty() || !detailMap.containsKey(modelName)) {
                    continue;
                }

                double val = getTransformedInstantValue(item);
                ModelInvocationDetailsVo vo = detailMap.get(modelName);

                switch (metricName) {
                    case METRIC_VRAM: // all_model_invocation_details_vram_capacity
                        vo.setVramCapacity(formatDecimal(val, 1)); // GB
                        break;
                    case METRIC_INVOCATION:  // all_model_invocation_detailes_total_invocation
                        invocationMap.put(modelName, val);
                        vo.setTotalInvocations(formatDecimal(val / 1000.0, 0)); // 千次
                        break;
                    case METRIC_TOKEN:  // all_model_invocation_detailes_total_token
                        vo.setTotalTokens(formatDecimal(val / 1_000_000_000.0, 1)); // Billion
                        break;
//                    case METRIC_INVOCATION_FAILED:
//                        failedMap.put(modelName, val);
//                        break;
                    default:
                        break;
                }
            }
        }

        // 失败率
        for (Map.Entry<String, ModelInvocationDetailsVo> entry : detailMap.entrySet()) {
            String modelName = entry.getKey();
            double total = invocationMap.getOrDefault(modelName, 0D);
            double failed = failedMap.getOrDefault(modelName, 0D);
            if (total > 0) {
                entry.getValue().setErrorRateOfInvocations(
                        formatDecimal(failed / total * 100, 2));
            }
        }

        return new ArrayList<>(detailMap.values());
    }

    /** label_name_map 可能把 model_name 映射成中文名，需兼容 */
    private String resolveModelNameLabelKey(PromMetricLibEntity entity) {
        Map<String, String> labelNameMap = entity.getLabelNameMap();
        if (labelNameMap != null && labelNameMap.containsKey("model_name")) {
            return labelNameMap.get("model_name");
        }
        return "model_name";
    }

    private double getTransformedInstantValue(Map<String, Object> item) {
        double[] values = (double[]) item.get("values");
        if (values != null && values.length > 0) {
            return values[0];
        }
        Object valueObj = item.get("value");
        if (valueObj != null) {
            List<?> pair = asList(valueObj);
            if (pair.size() >= 2) {
                return parseDoubleValue(pair.get(1));
            }
        }
        return 0D;
    }

    private String toStringVal(Object v) {
        return v == null ? null : String.valueOf(v).trim();
    }

    private String formatDecimal(double val, int scale) {
        return BigDecimal.valueOf(val).setScale(scale, RoundingMode.HALF_UP).toPlainString();
    }

    private String currentTime(){
        long now = System.currentTimeMillis() / 1000;
        String time = String.valueOf(now);
        return time;
    }

    private Set<String> extractModelNames(List<MetricQueryTaskResult> taskResults) {
        Set<String> modelNames = new LinkedHashSet<>();
        for (MetricQueryTaskResult task : taskResults) {
            if (!"all_model_invocation_details".equals(task.entity.getMetricName())) {
                continue;
            }
            for (Map<String, Object> item : task.transformedVO.getResult()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> metric = (Map<String, Object>) item.get("metric");
                if (metric == null) continue;
                String modelName = toStringVal(metric.get("model_name"));
                if (isValidModelName(modelName)) {
                    modelNames.add(modelName);
                }
            }
        }
        return modelNames;
    }

    /**
     * 过滤随机串/无效 model_name。
     * 合法示例: qwen1.5-32b-qlora-fsdp-xintong-v4-merge-pyen
     * 非法示例: adc897cbc1651d4762ad212c0e7195aea38f689b00eee86c6398f874a031039a
     */
    private boolean isValidModelName(String modelName) {
        if (modelName == null || modelName.isEmpty()) {
            return false;
        }

        String name = modelName.trim();

        // 占位/无效值
        if ("unknown".equalsIgnoreCase(name)
                || "null".equalsIgnoreCase(name)
                || "none".equalsIgnoreCase(name)
                || "default".equalsIgnoreCase(name)
                || "n/a".equalsIgnoreCase(name)) {
            return false;
        }

        // UUID
        if (name.matches("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")) {
            return false;
        }

        // 长 hex 串（container_id / hash），32 位及以上纯十六进制
        if (name.length() >= 32 && name.matches("^[0-9a-fA-F]+$")) {
            return false;
        }

        // 纯数字
        if (name.matches("^\\d+$")) {
            return false;
        }

        // 合法模型名至少包含一个字母
        if (!name.matches(".*[A-Za-z].*")) {
            return false;
        }

        return true;
    }
    private List<ModelInvocationDetailsVo> mockData(){
        List<ModelInvocationDetailsVo> result = new ArrayList<>();
        ModelInvocationDetailsVo mock = new ModelInvocationDetailsVo();
        mock.setModelName("Qwen2.5-72B"); // DeepSeek-R1-671B   GLM-4-PlUS   Legacy-LM-13B
        mock.setVramCapacity("103.2");
        mock.setTotalInvocations("588");
        mock.setTotalTokens("78.2");
        result.add(mock);

        ModelInvocationDetailsVo mock1 = new ModelInvocationDetailsVo();
        mock1.setModelName("DeepSeek-R1-671B"); // DeepSeek-R1-671B   GLM-4-PlUS   Legacy-LM-13B
        mock1.setVramCapacity("203.2");
        mock1.setTotalInvocations("888");
        mock1.setTotalTokens("508.2");
        result.add(mock1);

        ModelInvocationDetailsVo mock2 = new ModelInvocationDetailsVo();
        mock2.setModelName("GLM-4-PlUS"); // DeepSeek-R1-671B   GLM-4-PlUS   Legacy-LM-13B
        mock2.setVramCapacity("303.2");
        mock2.setTotalInvocations("659");
        mock2.setTotalTokens("158.2");
        result.add(mock2);
        ModelInvocationDetailsVo mock3 = new ModelInvocationDetailsVo();
        mock3.setModelName("Legacy-LM-13B"); // DeepSeek-R1-671B   GLM-4-PlUS   Legacy-LM-13B
        mock3.setVramCapacity("603.2");
        mock3.setTotalInvocations("702");
        mock3.setTotalTokens("98.2");
        result.add(mock3);
        return result;
    }

    public PromMetricLib getPromMetricLib(String metricChnName) {

        LambdaQueryWrapper<PromMetricLib> queryWrapper = new LambdaQueryWrapper<PromMetricLib>()
                .eq(PromMetricLib::getMetricChnName, metricChnName.trim())
                .eq(PromMetricLib::getStatus, DashboardConstant.ENABLE)
                .last("LIMIT 1");
        // false：多条时不抛异常，配合 LIMIT 1 取一条
        return promMetricLibService.getOne(queryWrapper, false);
    }
}
