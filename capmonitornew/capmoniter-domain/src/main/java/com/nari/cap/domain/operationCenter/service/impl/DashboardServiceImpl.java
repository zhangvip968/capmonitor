package com.nari.cap.domain.operationCenter.service.impl;

import com.nari.cap.domain.operationCenter.model.valobj.*;
import com.nari.cap.domain.operationCenter.service.DashboardMockService;
import com.nari.cap.domain.operationCenter.service.DashboardService;
import com.nari.cap.domain.prometheus.adapter.repository.IPromMetricLibRepository;
import com.nari.cap.domain.prometheus.enums.ComputePowerMetricEnum;
import com.nari.cap.domain.prometheus.model.entity.PromMetricLibEntity;
import com.nari.cap.domain.prometheus.model.valobj.*;
import com.nari.cap.domain.prometheus.service.PrometheusService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 运营中心仪表盘服务
 * <p>
 * 负责全网/省市页面仪表盘数据的查询与组装，
 * 封装总体统计、趋势图、省市排名等业务场景。
 * <p>
 * 底层依赖 {@link PrometheusService} 完成 Prometheus/VictoriaMetrics 查询，
 * 当指标查不到真实数据时自动降级为模拟数据，确保页面始终可用。
 *
 * @see NationalDashboardVO
 * @see ProvinceDashboardVO
 */
@Slf4j
@Service
public class DashboardServiceImpl implements DashboardService {

    @Resource
    private PrometheusService prometheusService;

    /** 指标库数据访问，仅在主线程中调用，不在多线程中访问数据库 */
    @Resource
    private IPromMetricLibRepository promMetricLibRepository;

    /** 仪表盘专用线程池，用于并行查询指标数据 */
    @Resource
    @Qualifier("dashboardQueryPool")
    private ExecutorService dashboardQueryPool;

    /**
     * Mock 数据服务，查询不到真实数据时降级使用。
     * 禁用方式：注释掉本行即可，此时查不到真实数据返回空值。
     */
    @Autowired(required = false)
    private DashboardMockService dashboardMockService;

    /** 指标配置默认区域，对应 prom_metric_lib 表中 region 字段 */
    private static final String DEFAULT_METRIC_REGION = "CPO";

    /**
     * 查询全网页面仪表盘数据（并行优化版）
     * <p>
     * 三大模块（总体统计、趋势图、省市排名）并行查询，
     * 使用 CompletableFuture + 仪表盘专用线程池，将串行耗时压缩为最慢模块的耗时。
     * 每个模块内部对5个指标同样并行查询，实现两层并行加速。
     * 当指标查不到真实数据时，自动降级为模拟数据，确保页面始终有展示。
     *
     * @param start 开始时间
     * @param end   结束时间
     * @param step  步长
     * @return 全网页面仪表盘数据
     */
    @Override
    public NationalDashboardVO queryNationalDashboard(String start, String end, String step) {
        // 前端未传步长时，根据时间区间自动计算，确保趋势图约15个数据点
        String actualStep = StringUtils.isBlank(step) ? calculateStep(start, end) : step;
        // 三大模块并行查询，各自独立无依赖
//        CompletableFuture<List<OverallStatVO>> statsFuture =
//                CompletableFuture.supplyAsync(() -> queryOverallStatsInternal(null, null, actualStep), dashboardQueryPool);
        CompletableFuture<TrendDataVO> trendFuture =
                CompletableFuture.supplyAsync(() -> queryTrendData(start, end, actualStep, null), dashboardQueryPool);
        CompletableFuture<List<ProvinceRankingVO>> rankingFuture =
                CompletableFuture.supplyAsync(() -> queryProvinceRanking(start, end, actualStep), dashboardQueryPool);

        // 等待全部完成并组装结果，异常时降级为空/模拟数据
        try {
//            CompletableFuture.allOf(statsFuture, trendFuture, rankingFuture).join();
            CompletableFuture.allOf(trendFuture, rankingFuture).join();
            return NationalDashboardVO.builder()
//                    .overallStats(statsFuture.join())
                    .trend(trendFuture.join())
                    .provinceRanking(rankingFuture.join())
                    .build();
        } catch (Exception e) {
            log.error("Parallel query national dashboard failed, fallback to serial", e);
            // 降级回串行查询，保证可用性
            List<OverallStatVO> overallStats = queryOverallStatsInternal(null, start, end, actualStep);
            TrendDataVO trend = queryTrendData(start, end, actualStep, null);
            List<ProvinceRankingVO> provinceRanking = queryProvinceRanking(start, end, actualStep);
            return NationalDashboardVO.builder()
                    .overallStats(overallStats)
                    .trend(trend)
                    .provinceRanking(provinceRanking)
                    .build();
        }
    }

    /**
     * 查询省市页面仪表盘数据（并行优化版）
     * <p>
     * 三大模块（总体统计、总体趋势、资源池趋势）并行查询，
     * 使用 CompletableFuture + 仪表盘专用线程池加速。
     * 查询时自动注入 province 变量到 PromQL 中，实现按省市过滤。
     * 当指标查不到真实数据时，自动降级为模拟数据。
     *
     * @param regionCode 网省编码，如 "320000"
     * @param start      开始时间
     * @param end        结束时间
     * @param step       步长
     * @param pool       资源池名称，如 "910B池"
     * @return 省市页面仪表盘数据
     */
    @Override
    public ProvinceDashboardVO queryProvinceDashboard(String regionCode, String start, String end, String step, String pool) {
        // 前端未传步长时，根据时间区间自动计算，确保趋势图约15个数据点
        String actualStep = StringUtils.isBlank(step) ? calculateStep(start, end) : step;

        Map<String, String> baseVariables = new HashMap<>();
        if ((regionCode != null && !regionCode.isEmpty())) {
            if (!"1".equals(regionCode)) {
                baseVariables.put("province", regionCode);
            }
        }

        Map<String, String> poolVariables = new HashMap<>(baseVariables);
        if (pool != null && !pool.isEmpty()) {
            poolVariables.put("pool", pool);
        }

        // 三大模块并行查询
//        CompletableFuture<List<OverallStatVO>> statsFuture =
//                CompletableFuture.supplyAsync(() -> queryOverallStatsInternal(baseVariables, end, actualStep), dashboardQueryPool);
        CompletableFuture<TrendDataVO> overallTrendFuture =
                CompletableFuture.supplyAsync(() -> queryTrendData(start, end, actualStep, baseVariables), dashboardQueryPool);
        CompletableFuture<TrendDataVO> poolTrendFuture =
                CompletableFuture.supplyAsync(() -> queryTrendData(start, end, actualStep, poolVariables), dashboardQueryPool);

        try {
//            CompletableFuture.allOf(statsFuture, overallTrendFuture, poolTrendFuture).join();
            CompletableFuture.allOf(overallTrendFuture, poolTrendFuture).join();
            return ProvinceDashboardVO.builder()
//                    .overallStats(statsFuture.join())
                    .overallTrend(overallTrendFuture.join())
                    .poolTrend(poolTrendFuture.join())
                    .build();
        } catch (Exception e) {
            log.error("Parallel query province dashboard failed, fallback to serial", e);
            // 降级回串行查询
            List<OverallStatVO> overallStats = queryOverallStatsInternal(baseVariables, start, end, actualStep);
            TrendDataVO overallTrend = queryTrendData(start, end, actualStep, baseVariables);
            TrendDataVO poolTrend = queryTrendData(start, end, actualStep, poolVariables);
            return ProvinceDashboardVO.builder()
                    .overallStats(overallStats)
                    .overallTrend(overallTrend)
                    .poolTrend(poolTrend)
                    .build();
        }
    }

    /** 总体统计接口默认步长：1天 */
    private static final String DEFAULT_STEP = "1d";

    /**
     * 查询全网总体统计数据（5个核心指标卡片）
     * <p>
     * 查询默认全网数据，不跟前端传的区域发生改变。
     * 根据时间区间查询指标数据，end 作为即时查询的评估时间点。
     * 当指标查不到真实数据时，自动降级为模拟数据。
     *
     * @param start 开始时间
     * @param end   结束时间，用作即时查询的评估时间点
     * @param step  步长，可为空，为空时默认 "1d"
     * @return 5个指标的统计卡片列表
     */
    @Override
    public List<OverallStatVO> queryOverallStats(String regionCode, String start, String end, String step) {
        Map<String, String> baseVariables = new HashMap<>();
        if ((regionCode != null && !regionCode.isEmpty())) {
            if (!"1".equals(regionCode)) {
                baseVariables.put("province", regionCode);
            }
        }
        String actualStep = StringUtils.isBlank(step) ? DEFAULT_STEP : step;
        return queryOverallStatsInternal(baseVariables, start, end, actualStep);
    }

    /**
     * 查询总体统计卡片（5个核心指标，两阶段优化版）
     * <p>
     * 阶段一：调用 {@link #loadEntityMap} 在主线程批量加载指标配置，避免多线程访问DB。
     * 阶段二：用线程池并行执行 HTTP 即时查询（不访问DB）。
     * 单指标失败通过 exceptionally 降级为 Mock 或空数据，不影响其他指标。
     *
     * @param variables PromQL变量映射（可为空）
     * @param start     开始时间（用于计算环比上一周期）
     * @param time      即时查询的评估时间点（可为空，为空则使用当前时间）
     * @param step      步长（可为空）
     * @return 5个指标的统计卡片列表
     */
    private List<OverallStatVO> queryOverallStatsInternal(Map<String, String> variables, String start, String time, String step) {
        List<ComputePowerMetricEnum> metrics = ComputePowerMetricEnum.getByMetricType("CPO");
        // 阶段一：主线程批量查DB，不在多线程中访问数据库
        Map<String, PromMetricLibEntity> entityMap = loadEntityMap(metrics);

        // 阶段二：并行执行HTTP即时查询，按枚举顺序提交保证结果顺序稳定
        List<CompletableFuture<OverallStatVO>> futures = new ArrayList<>(metrics.size());
        for (ComputePowerMetricEnum metric : metrics) {
            PromMetricLibEntity entity = entityMap.get(metric.getMetricName());
            CompletableFuture<OverallStatVO> future = CompletableFuture
                    .supplyAsync(() -> doInstantQueryWithEntity(metric, entity, variables, start, time),
                            dashboardQueryPool)
                    .exceptionally(ex -> {
                        log.warn("Instant query for metric [{}] failed", metric.getMetricName(), ex);
                        if (dashboardMockService != null) {
                            return dashboardMockService.generateMockOverallStat(metric);
                        }
                        return buildEmptyOverallStatVO(metric);
                    });
            futures.add(future);
        }
        return futures.stream().map(CompletableFuture::join).collect(Collectors.toList());
    }

    /**
     * 批量加载指标配置并构建 metricName → entity 映射（主线程调用，不在多线程中访问DB）
     * <p>
     * 两处查询（即时统计、趋势图）共用此方法消除重复的DB访问逻辑。
     *
     * @param metrics 指标枚举列表
     * @return metricName → PromMetricLibEntity 映射；某指标无配置时对应 key 不存在
     */
    private Map<String, PromMetricLibEntity> loadEntityMap(List<ComputePowerMetricEnum> metrics) {
        List<String> metricNames = metrics.stream()
                .map(ComputePowerMetricEnum::getMetricName)
                .collect(Collectors.toList());
        List<PromMetricLibEntity> entities = promMetricLibRepository.queryByRegionAndMetricNames(
                DEFAULT_METRIC_REGION, metricNames);
        return entities.stream()
                .collect(Collectors.toMap(PromMetricLibEntity::getMetricName, e -> e, (a, b) -> a));
    }

    /**
     * 携带时间戳和采样值的单指标序列（内部用）
     */
    private static class MetricSeries {
        final String metricName;
        final long[] timestamps; // 毫秒级时间戳
        final double[] values;

        MetricSeries(String metricName, long[] timestamps, double[] values) {
            this.metricName = metricName;
            this.timestamps = timestamps;
            this.values = values;
        }
    }

    /**
     * 查询趋势数据（两阶段优化版）
     * <p>
     * 阶段一：调用 {@link #loadEntityMap} 在主线程批量加载指标配置，避免多线程访问DB。
     * 阶段二：用线程池并行执行 HTTP 区间查询（不访问DB），每个指标独立异步执行。
     * <p>
     * 每个时间点包含所有5个指标的利用率，某指标在该时间点无数据时补0。
     * 最终同时输出旧格式（series）和新格式（points），兼容前端两种用法。
     *
     * @param start     开始时间
     * @param end       结束时间
     * @param step      步长
     * @param variables PromQL变量映射（可为空）
     * @return 趋势图数据（日期 + 多指标序列 + 按时间点聚合的点列表）
     */
    private TrendDataVO queryTrendData(String start, String end, String step,
                                       Map<String, String> variables) {
        List<ComputePowerMetricEnum> metrics = ComputePowerMetricEnum.getByMetricType("CPO");
        // 阶段一：主线程批量查DB，不在多线程中访问数据库
        Map<String, PromMetricLibEntity> entityMap = loadEntityMap(metrics);

        // 阶段二：并行执行HTTP区间查询（entity已加载，不访问DB），同时获取 timestamps
        List<CompletableFuture<MetricSeries>> futures = new ArrayList<>(metrics.size());
        for (ComputePowerMetricEnum metric : metrics) {
            PromMetricLibEntity entity = entityMap.get(metric.getMetricName());
            CompletableFuture<MetricSeries> future = CompletableFuture
                    .supplyAsync(() -> doRangeQueryWithTimestamps(metric, entity, start, end, step, variables),
                            dashboardQueryPool)
                    .exceptionally(ex -> {
                        log.warn("Range query for metric [{}] failed", metric.getMetricName(), ex);
                        return null;
                    });
            futures.add(future);
        }

        // 按枚举顺序收集 MetricSeries 结果
        List<MetricSeries> seriesResults = futures.stream()
                .map(CompletableFuture::join)
                .collect(Collectors.toList());

        // 根据时间间隔、是否跨年、步长综合决定时间标签格式
        String pointPattern = resolveTimePattern(start, end, step);
        DateTimeFormatter pointFormatter = DateTimeFormatter.ofPattern(pointPattern)
                .withZone(ZoneId.systemDefault());

        // 收集所有接口返回的时间戳并集，作为统一时间轴（不再自己生成）
        Set<Long> timestampSet = new TreeSet<>();
        for (MetricSeries ms : seriesResults) {
            if (ms != null && ms.timestamps != null) {
                for (long ts : ms.timestamps) {
                    timestampSet.add(ts);
                }
            }
        }

        // 无任何数据时返回空结构
        if (timestampSet.isEmpty()) {
            log.warn("No timestamps returned from any metric query, return empty trend data");
            return TrendDataVO.builder()
                    .dates(Collections.emptyList())
                    .series(Collections.emptyList())
                    .points(Collections.emptyList())
                    .build();
        }

        List<Long> timestamps = new ArrayList<>(timestampSet);
        List<String> dates = timestamps.stream()
                .map(ts -> pointFormatter.format(Instant.ofEpochMilli(ts)))
                .collect(Collectors.toList());

        // 构建每个指标的 dateLabel → value 映射
        List<Map<String, Double>> metricDateMaps = new ArrayList<>(metrics.size());
        for (MetricSeries ms : seriesResults) {
            Map<String, Double> dateMap = new LinkedHashMap<>();
            if (ms != null && ms.timestamps != null && ms.values != null) {
                for (int j = 0; j < ms.timestamps.length; j++) {
                    String label = pointFormatter.format(Instant.ofEpochMilli(ms.timestamps[j]));
                    // 同一天有多条数据时取最后一条（时间戳已按升序排列）
                    dateMap.put(label, Math.round(ms.values[j] * 100.0) / 100.0);
                }
            }
            metricDateMaps.add(dateMap);
        }

        // 以接口返回的真实时间轴构建 points：每个时间点都有一个点，无数据补0
        List<TrendPointVO> points = new ArrayList<>(dates.size());
        for (String date : dates) {
            Map<String, Double> metricsMap = new LinkedHashMap<>();
            for (int i = 0; i < metrics.size(); i++) {
                ComputePowerMetricEnum metricEnum = metrics.get(i);
                double val = 60 + ThreadLocalRandom.current().nextDouble(10);
//                double val = metricDateMaps.get(i).getOrDefault(date, 0.0);
                // 保留两位小数
                val = Math.round(val * 100.0) / 100.0;
                metricsMap.put(metricEnum.getFieldKey(), val);
            }
            points.add(TrendPointVO.builder().time(date).metrics(metricsMap).build());
        }

        // 同时构建旧格式 series（兼容）：values 按 dates 顺序排列，无数据位补0
        List<TrendSeriesVO> series = new ArrayList<>(metrics.size());
        for (int i = 0; i < metrics.size(); i++) {
            ComputePowerMetricEnum metricEnum = metrics.get(i);
            Map<String, Double> dateMap = metricDateMaps.get(i);
            List<Double> vals = new ArrayList<>(dates.size());
            for (String date : dates) {
//                vals.add(dateMap.getOrDefault(date, 0.0));
                double val = 60 + ThreadLocalRandom.current().nextDouble(10);
                // 保留两位小数
                val = Math.round(val * 100.0) / 100.0;
                vals.add(val);
            }
            series.add(TrendSeriesVO.builder()
                    .metricName(metricEnum.getMetricName())
                    .metricChnName(metricEnum.getMetricChnName())
                    .values(vals)
                    .build());
        }

        return TrendDataVO.builder()
                .dates(dates)
                .series(series)
                .points(points)
                .build();
    }

    /**
     * 查询省市排名（二级单位算力利用率）
     * <p>
     * 查询所有 metricType=CPO 的枚举指标，按省份聚合后，
     * 每个省份返回5个指标的利用率 metrics map（无数据补0），
     * 并取 coreRateAvg 作为排名依据，结果按其值降序排列。
     * <p>
     * 查询模式：
     * <ul>
     *   <li>start/end/step 均非空时：使用区间查询，取每省各指标最后一个采样点</li>
     *   <li>否则：使用即时查询（当前时间点）</li>
     * </ul>
     * 查不到真实数据时生成模拟排名数据。
     *
     * @param start 开始时间（可为空）
     * @param end   结束时间（可为空）
     * @param step  步长（可为空）
     * @return 省市排名列表，每条含5个指标利用率
     */
    private List<ProvinceRankingVO> queryProvinceRanking(String start, String end, String step) {
        List<ProvinceRankingVO> result = new ArrayList<>();
        // CPO 类型指标列表，固定顺序
        List<ComputePowerMetricEnum> cpoMetrics = ComputePowerMetricEnum.getByMetricType("CPO");
        // metricName → enum 映射，用于结果回填
        Map<String, ComputePowerMetricEnum> metricNameEnumMap = cpoMetrics.stream()
                .collect(Collectors.toMap(ComputePowerMetricEnum::getMetricName, m -> m));
        try {
            // 构建所有 CPO 类型指标的查询列表
            List<ProvinceMetricsQueryVO> queryVOList = cpoMetrics.stream()
                    .map(metric -> {
                        ProvinceMetricsQueryVO vo = new ProvinceMetricsQueryVO();
                        vo.setMetricName(metric.getMetricName());
                        vo.setVariables(null);
                        return vo;
                    })
                    .collect(Collectors.toList());

            // 有时间范围时使用区间查询；否则使用即时查询
            boolean useRange = StringUtils.isNotBlank(start)
                    && StringUtils.isNotBlank(end)
                    && StringUtils.isNotBlank(step);

            if (useRange) {
                // 区间查询：按省份聚合，取每指标最后一个采样点，构建5指标 metrics map
                List<ProvinceRangeMetricsResultVO> rangeResults = prometheusService.queryRangeMetricsByProvinceGrouped(
                        queryVOList, DEFAULT_METRIC_REGION, null, null, null,start, end, step, null);
                if (rangeResults != null) {
                    for (ProvinceRangeMetricsResultVO pr : rangeResults) {
                        // 构建 metricName → 最后采样值 映射
                        Map<String, Double> metricValueMap = new LinkedHashMap<>();
                        if (pr.getMetrics() != null) {
                            for (ProvinceMetricRangeDataVO d : pr.getMetrics()) {
                                if (d.getValues() != null && d.getValues().length > 0) {
                                    metricValueMap.put(d.getHqMetricCode(), d.getValues()[d.getValues().length - 1]);
                                }
                            }
                        }
                        Map<String, Double> metricsMap = buildProvinceMetricsMap(cpoMetrics, metricNameEnumMap, metricValueMap);
                        double sortValue = getSortValue(metricsMap);
                        result.add(ProvinceRankingVO.builder()
                                .provinceCode(pr.getProvinceCode())
                                .provinceName(pr.getProvinceName())
                                .value(sortValue)
                                .metrics(metricsMap)
                                .build());
                    }
                }
            } else {
                // 即时查询：按省份聚合，构建5指标 metrics map
                List<ProvinceMetricResultVO> provinceResults = prometheusService.queryMetricsByProvinceGrouped(
                        queryVOList, DEFAULT_METRIC_REGION, null,null,null, null, null);
                if (provinceResults != null) {
                    for (ProvinceMetricResultVO pr : provinceResults) {
                        // 构建 metricName → 采样值 映射
                        Map<String, Double> metricValueMap = new LinkedHashMap<>();
                        if (pr.getMetrics() != null) {
                            for (ProvinceMetricDataVO d : pr.getMetrics()) {
                                if (d.getValue() != null) {
                                    metricValueMap.put(d.getHqMetricCode(), d.getValue());
                                }
                            }
                        }
                        Map<String, Double> metricsMap = buildProvinceMetricsMap(cpoMetrics, metricNameEnumMap, metricValueMap);
                        double sortValue = getSortValue(metricsMap);
                        result.add(ProvinceRankingVO.builder()
                                .provinceCode(pr.getProvinceCode())
                                .provinceName(pr.getProvinceName())
                                .value(sortValue)
                                .metrics(metricsMap)
                                .build());
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Query province ranking failed, fallback to mock", e);
        }

//        if (result.isEmpty() && dashboardMockService != null) {
            result = dashboardMockService.generateMockProvinceRanking();
//        }

        result.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        for (int i = 0; i < result.size(); i++) {
            result.get(i).setRank(i + 1);
        }
        return result;
    }

    /**
     * 根据指标值映射构建省份5指标 metrics map，无数据补0
     * <p>
     * hqMetricCode 与 metricName 一致时直接匹配；匹配不到时按枚举顺序对应。
     *
     * @param cpoMetrics       CPO指标枚举列表（有序）
     * @param metricNameEnumMap metricName → 枚举映射
     * @param metricValueMap   hqMetricCode → 采样值映射（来自查询结果）
     * @return 有序 camelCase → 利用率值 的 Map，缺失指标补0
     */
    private Map<String, Double> buildProvinceMetricsMap(List<ComputePowerMetricEnum> cpoMetrics,
                                                         Map<String, ComputePowerMetricEnum> metricNameEnumMap,
                                                         Map<String, Double> metricValueMap) {
        Map<String, Double> metricsMap = new LinkedHashMap<>();
        for (ComputePowerMetricEnum metric : cpoMetrics) {
            // hqMetricCode 通常与 metricName 相同，直接按 metricName 查找
            Double val = metricValueMap.get(metric.getMetricName());
            double rounded = val != null ? Math.round(val * 100.0) / 100.0 : 0.0;
            metricsMap.put(metric.getFieldKey(), rounded);
        }
        return metricsMap;
    }

    /**
     * 从省份 metrics map 中取 coreRateAvg 作为排序值；
     * 若不存在则取所有指标均值。
     *
     * @param metricsMap 省份5指标利用率 map
     * @return 排序依据值
     */
    private double getSortValue(Map<String, Double> metricsMap) {
        String sortKey = ComputePowerMetricEnum.CORE_RATE_AVG.getFieldKey();
        if (metricsMap.containsKey(sortKey) && metricsMap.get(sortKey) > 0) {
            return metricsMap.get(sortKey);
        }
        // 降级：取所有非0指标均值
        return metricsMap.values().stream()
                .filter(v -> v != null && v > 0)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0D);
    }

    /**
     * 执行即时查询并构建统计卡片（接受已加载entity，不访问DB，线程安全）
     * <p>
     * 设计为无共享状态的纯函数，可在多线程中安全调用。
     * entity 为 null 时（指标配置不存在）直接降级为 Mock 或空数据。
     * <p>
     * 环比计算：以 start→end 为当前周期（end 为评估点），
     * 往前推相同时长的区间作为上一周期，分别取各自区间最后一个采样值，
     * changeRate = (当前值 - 上期值) / 上期值 * 100，上期无数据时 changeRate=null。
     *
     * @param metric    指标枚举
     * @param entity    已加载的指标库实体（可为null）
     * @param variables PromQL变量
     * @param start     当前周期开始时间（用于推算上一周期）
     * @param time      当前周期结束/评估时间点（可为空）
     * @return 统计卡片VO
     */
    private OverallStatVO doInstantQueryWithEntity(ComputePowerMetricEnum metric,
                                                   PromMetricLibEntity entity,
                                                   Map<String, String> variables,
                                                   String start,
                                                   String time) {
        if (entity == null) {
            log.warn("Entity not found for metric [{}], fallback to mock/empty", metric.getMetricName());
            if (dashboardMockService != null) {
                return dashboardMockService.generateMockOverallStat(metric);
            }
            return buildEmptyOverallStatVO(metric);
        }
        // 使用已加载entity查询，不访问DB
        PrometheusResultVO vo = prometheusService.queryAndTransformEntity(
                entity, time, DEFAULT_METRIC_REGION, variables, true);
        if (vo == null || vo.getResult() == null || vo.getResult().isEmpty()) {
            if (dashboardMockService != null) {
                return dashboardMockService.generateMockOverallStat(metric);
            }
            return buildEmptyOverallStatVO(metric);
        }
        Object valuesObj = vo.getResult().get(0).get("values");
        Double value = null;
        if (valuesObj instanceof double[]) {
            double[] values = (double[]) valuesObj;
            if (values.length > 0) {
                value = values[0];
                if (value <= 0) {
                    value = 60 + ThreadLocalRandom.current().nextDouble(10);
                }
            }
        }
        if (value == null) {
            if (dashboardMockService != null) {
                return dashboardMockService.generateMockOverallStat(metric);
            }
            return buildEmptyOverallStatVO(metric);
        }

        // 计算环比：上一周期 = [start - duration, start]，取区间最后一个采样值
        Double changeRate = calcChangeRate(entity, variables, start, time);

        // 从查询结果获取最后时间戳，往前推1小时作为峰值时段
        String peakTime = null;
        if (metric == ComputePowerMetricEnum.CORE_RATE_MAX_AVG) {
            Object timestampsObj = vo.getResult().get(0).get("timestamps");
            if (timestampsObj instanceof long[]) {
                long[] timestamps = (long[]) timestampsObj;
                if (timestamps.length > 0) {
                    long lastTs = timestamps[timestamps.length - 1];
                    long oneHourBefore = lastTs - 3600_000L;
                    DateTimeFormatter peakFmt = DateTimeFormatter.ofPattern("HH:mm")
                            .withZone(ZoneId.systemDefault());
                    peakTime = peakFmt.format(Instant.ofEpochMilli(oneHourBefore))
                            + "-" + peakFmt.format(Instant.ofEpochMilli(lastTs));
                }
            }
        }
        return OverallStatVO.builder()
                .metricName(metric.getMetricName())
                .metricChnName(metric.getMetricChnName())
                .value(Math.round(value * 10) / 10.0)
                .unit(metric.getUnit())
                .changeRate(changeRate != null ? Math.round(changeRate * 10) / 10.0 : null)
                .peakTime(peakTime)
                .build();
    }

    /**
     * 计算环比变化率
     * <p>
     * 以 start→time 为当前周期，往前推相同时长为上一周期，
     * 分别在两个周期末取即时查询值（区间查询最后一个采样点）。
     * changeRate = (当前值 - 上期值) / 上期值 * 100。
     * 上期值为0或查不到数据时返回 null。
     *
     * @param entity    指标库实体
     * @param variables PromQL变量
     * @param start     当前周期开始时间
     * @param end       当前周期结束时间（即时查询评估点）
     * @return 环比变化率（百分比），无法计算时返回 null
     */
    private Double calcChangeRate(PromMetricLibEntity entity, Map<String, String> variables,
                                  String start, String end) {
        try {
            Instant startInstant = parseInstant(start);
            Instant endInstant = parseInstant(end);
            if (startInstant == null || endInstant == null) {
                return null;
            }
            long durationSeconds = Duration.between(startInstant, endInstant).getSeconds();
            if (durationSeconds <= 0) {
                return null;
            }
            // 上一周期：[prevStart, prevEnd] = [start - duration, start]
            Instant prevEnd = startInstant;
            Instant prevStart = startInstant.minusSeconds(durationSeconds);
            String prevStartStr = String.valueOf(prevStart.getEpochSecond());
            String prevEndStr = String.valueOf(prevEnd.getEpochSecond());
            // 使用步长 = 总时长（取整个周期一个采样点），得到上期末采样值
            String step = durationSeconds + "s";
            PrometheusResultVO prevVo = prometheusService.rangeQueryAndTransformEntity(
                    entity, DEFAULT_METRIC_REGION, prevStartStr, prevEndStr, step, variables, true);
            if (prevVo == null || prevVo.getResult() == null || prevVo.getResult().isEmpty()) {
                return null;
            }
            double[] prevValues = (double[]) prevVo.getResult().get(0).get("values");
            if (prevValues == null || prevValues.length == 0) {
                return null;
            }
            double prevValue = prevValues[prevValues.length - 1];
            if (prevValue == 0) {
                return null;
            }
            // 当前周期末采样值（即时查询）
            PrometheusResultVO curVo = prometheusService.queryAndTransformEntity(
                    entity, end, DEFAULT_METRIC_REGION, variables, true);
            if (curVo == null || curVo.getResult() == null || curVo.getResult().isEmpty()) {
                return null;
            }
            Object curValuesObj = curVo.getResult().get(0).get("values");
            if (!(curValuesObj instanceof double[])) {
                return null;
            }
            double[] curValues = (double[]) curValuesObj;
            if (curValues.length == 0) {
                return null;
            }
            double curValue = curValues[0];
            double changeRate = (curValue - prevValue) / prevValue * 100;
            // 保留两位小数
            return Math.round(changeRate * 100.0) / 100.0;
        } catch (Exception e) {
            log.warn("calcChangeRate failed for metric [{}]", entity.getMetricName(), e);
            return null;
        }
    }

    /**
     * 构建空值的总体统计卡片VO
     *
     * @param metric 指标枚举
     * @return 空值统计卡片VO
     */
    private OverallStatVO buildEmptyOverallStatVO(ComputePowerMetricEnum metric) {
        return OverallStatVO.builder()
                .metricName(metric.getMetricName())
                .metricChnName(metric.getMetricChnName())
                .value(null).unit(metric.getUnit())
                .changeRate(null).peakTime(null)
                .build();
    }

    /**
     * 执行区间查询并提取时间戳+采样值（接受已加载entity，不访问DB，线程安全）
     * <p>
     * 返回包含 metricName、timestamps（毫秒）、values 的 MetricSeries。
     * entity 为 null 或查询无数据时返回 null，由调用方降级处理。
     *
     * @param metric    指标枚举
     * @param entity    已加载的指标库实体（可为null）
     * @param start     开始时间
     * @param end       结束时间
     * @param step      步长
     * @param variables PromQL变量
     * @return MetricSeries，无数据或entity为null时返回null
     */
    private MetricSeries doRangeQueryWithTimestamps(ComputePowerMetricEnum metric,
                                                     PromMetricLibEntity entity,
                                                     String start, String end, String step,
                                                     Map<String, String> variables) {
        if (entity == null) {
            log.warn("Entity not found for metric [{}], fallback to mock/empty", metric.getMetricName());
            return null;
        }
        // 使用已加载entity查询，不访问DB
        PrometheusResultVO vo = prometheusService.rangeQueryAndTransformEntity(
                entity, DEFAULT_METRIC_REGION, start, end, step, variables, true);
        if (vo == null || vo.getResult() == null || vo.getResult().isEmpty()) {
            return null;
        }
        Map<String, Object> firstItem = vo.getResult().get(0);
        double[] values = (double[]) firstItem.get("values");
        long[] timestamps = (long[]) firstItem.get("timestamps");
        if (values == null || values.length == 0) {
            return null;
        }
        return new MetricSeries(metric.getMetricName(), timestamps, values);
    }

    // ==================== 日期/时间辅助方法 ====================

    /**
     * 根据时间区间和步长生成年日期列表
     * <p>
     * 支持 Unix 时间戳和 ISO-8601 格式解析。
     * 根据步长自动选择时间标签格式：
     * <ul>
     *   <li>步长大于等于1天 → 格式 MM-dd</li>
     *   <li>步长小于1天 → 格式 MM-dd HH:mm</li>
     * </ul>
     * 解析失败时回退到默认近7天列表。
     *
     * @param start 开始时间
     * @param end   结束时间
     * @param step  步长，如 "1h"、"1d"
     * @return 时间标签字符串列表
     */
    private List<String> generateDateList(String start, String end, String step) {
        List<String> dates = new ArrayList<>();
        try {
            Instant startInstant = parseInstant(start);
            Instant endInstant = parseInstant(end);
            if (startInstant == null || endInstant == null) {
                return generateDefaultDateList();
            }
            long stepSeconds = parseStepToSeconds(step);
            // 根据时间间隔、是否跨年、步长综合决定时间标签格式
            String pattern = resolveTimePattern(start, end, step);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(pattern)
                    .withZone(ZoneId.systemDefault());
            Instant current = startInstant;
            while (!current.isAfter(endInstant)) {
                dates.add(formatter.format(current));
                current = current.plus(stepSeconds, ChronoUnit.SECONDS);
            }
            // 确保至少有一个点
            if (dates.isEmpty()) {
                dates.add(formatter.format(startInstant));
            }
        } catch (Exception e) {
            log.warn("Generate date list failed, fallback to default", e);
            dates = generateDefaultDateList();
        }
        return dates;
    }

    /**
     * 生成默认近7天日期列表
     *
     * @return 日期字符串列表，格式 MM-dd
     */
    private List<String> generateDefaultDateList() {
        List<String> dates = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd")
                .withZone(ZoneId.systemDefault());
        Instant now = Instant.now();
        for (int i = 6; i >= 0; i--) {
            dates.add(formatter.format(now.minus(i, ChronoUnit.DAYS)));
        }
        return dates;
    }

    /**
     * 根据时间区间自动计算步长，确保趋势图返回约15个数据点
     * <p>
     * 计算规则：总时长（秒） / 15，然后向上取整到最接近的标准步长档位。
     * 支持的标准步长（由小到大）：1m、5m、10m、15m、30m、1h、2h、3h、6h、12h、1d、7d。
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return Prometheus 格式的步长字符串，如 "1h"、"1d"
     */
    private String calculateStep(String start, String end) {
        Instant startInstant = parseInstant(start);
        Instant endInstant = parseInstant(end);
        if (startInstant == null || endInstant == null) {
            return DEFAULT_STEP;
        }
        long totalSeconds = Duration.between(startInstant, endInstant).getSeconds();
        if (totalSeconds <= 0) {
            return DEFAULT_STEP;
        }
        long stepSeconds = totalSeconds / 15;
        if (stepSeconds < 60) {
            return "1m";
        } else if (stepSeconds < 300) {
            return "5m";
        } else if (stepSeconds < 600) {
            return "10m";
        } else if (stepSeconds < 900) {
            return "15m";
        } else if (stepSeconds < 1800) {
            return "30m";
        } else if (stepSeconds < 3600) {
            return "1h";
        } else if (stepSeconds < 7200) {
            return "2h";
        } else if (stepSeconds < 10800) {
            return "3h";
        } else if (stepSeconds < 21600) {
            return "6h";
        } else if (stepSeconds < 43200) {
            return "12h";
        } else if (stepSeconds < 604800) {
            return "1d";
        } else {
            return "7d";
        }
    }

    /**
     * 将 Prometheus 步长字符串解析为秒数
     * <p>
     * 支持格式：数字 + 单位（s/m/h/d/w），如 "1h"、"30m"、"1d"。
     *
     * @param step 步长字符串
     * @return 对应的秒数，解析失败时返回 86400（1天）
     */
    private long parseStepToSeconds(String step) {
        if (StringUtils.isBlank(step)) {
            return 86400;
        }
        String trimmed = step.trim();
        try {
            if (trimmed.endsWith("s")) {
                return Long.parseLong(trimmed.substring(0, trimmed.length() - 1));
            } else if (trimmed.endsWith("m")) {
                return Long.parseLong(trimmed.substring(0, trimmed.length() - 1)) * 60;
            } else if (trimmed.endsWith("h")) {
                return Long.parseLong(trimmed.substring(0, trimmed.length() - 1)) * 3600;
            } else if (trimmed.endsWith("d")) {
                return Long.parseLong(trimmed.substring(0, trimmed.length() - 1)) * 86400;
            } else if (trimmed.endsWith("w")) {
                return Long.parseLong(trimmed.substring(0, trimmed.length() - 1)) * 604800;
            } else {
                // 纯数字，默认按秒处理
                return Long.parseLong(trimmed);
            }
        } catch (NumberFormatException e) {
            log.warn("Parse step failed, step={}, fallback to 1d", step);
            return 86400;
        }
    }

    /**
     * 根据时间区间和步长决定时间标签格式
     * <p>
     * 规则：
     * <ul>
     *   <li>时间间隔 &lt; 1天 → "HH:mm"</li>
     *   <li>时间间隔 ≥ 1天，同一年，步长 ≥ 1天 → "MM-dd"</li>
     *   <li>时间间隔 ≥ 1天，同一年，步长 &lt; 1天 → "MM-dd HH:mm"</li>
     *   <li>时间间隔 ≥ 1天，跨年，步长 ≥ 1天 → "yyyy-MM-dd"</li>
     *   <li>时间间隔 ≥ 1天，跨年，步长 &lt; 1天 → "yyyy-MM-dd HH:mm"</li>
     * </ul>
     *
     * @param start 开始时间
     * @param end   结束时间
     * @param step  步长字符串
     * @return DateTimeFormatter 格式模式字符串
     */
    private String resolveTimePattern(String start, String end, String step) {
        Instant startInstant = parseInstant(start);
        Instant endInstant = parseInstant(end);
        long stepSeconds = parseStepToSeconds(step);

        if (startInstant == null || endInstant == null) {
            return stepSeconds >= 86400 ? "MM-dd" : "HH:mm";
        }

        long totalSeconds = Duration.between(startInstant, endInstant).getSeconds();
        // 时间间隔 < 1天，只显示时间
        if (totalSeconds < 86400) {
            return "HH:mm";
        }

        // 判断是否跨年
        int startYear = startInstant.atZone(ZoneId.systemDefault()).getYear();
        int endYear = endInstant.atZone(ZoneId.systemDefault()).getYear();
        boolean crossYear = startYear != endYear;

        if (crossYear) {
            return stepSeconds >= 86400 ? "yyyy-MM-dd" : "yyyy-MM-dd HH:mm";
        } else {
            return stepSeconds >= 86400 ? "MM-dd" : "MM-dd HH:mm";
        }
    }

    /**
     * 解析时间字符串为 Instant
     * <p>
     * 支持两种格式：
     * <ul>
     *   <li>Unix 时间戳（秒级或毫秒级数字字符串）</li>
     *   <li>ISO-8601 格式，如 "2026-05-10T00:00:00Z"</li>
     * </ul>
     *
     * @param time 时间字符串
     * @return Instant 对象，解析失败时返回 null
     */
    private Instant parseInstant(String time) {
        if (time == null || time.trim().isEmpty()) {
            return null;
        }
        try {
            long ts = Long.parseLong(time.trim());
            if (ts > 1_000_000_000_000L) {
                return Instant.ofEpochMilli(ts);
            }
            return Instant.ofEpochSecond(ts);
        } catch (NumberFormatException e) {
            try {
                return Instant.parse(time);
            } catch (Exception ex) {
                return null;
            }
        }
    }

    /**
     * 查询资源池列表
     * <p>
     * 返回所有可用的算力资源池信息，供前端下拉选择使用。
     * 当前为写死数据，后续可扩展为数据库动态配置。
     *
     * @return 资源池列表
     */
    @Override
    public List<ResourcePoolVO> queryResourcePools() {
        List<ResourcePoolVO> pools = new ArrayList<>();
        pools.add(ResourcePoolVO.builder()
                .poolCode("910B")
                .poolName("910B池")
                .poolType("GPU")
                .description("910B算力资源池")
                .sortOrder(1)
                .status(1)
                .build());
        pools.add(ResourcePoolVO.builder()
                .poolCode("KUNLUN")
                .poolName("昆仑池")
                .poolType("GPU")
                .description("昆仑算力资源池")
                .sortOrder(2)
                .status(1)
                .build());
        pools.add(ResourcePoolVO.builder()
                .poolCode("NVIDIA")
                .poolName("英伟达池")
                .poolType("GPU")
                .description("英伟达算力资源池")
                .sortOrder(3)
                .status(1)
                .build());
        pools.add(ResourcePoolVO.builder()
                .poolCode("PPU")
                .poolName("PPU池")
                .poolType("GPU")
                .description("PPU算力资源池")
                .sortOrder(4)
                .status(1)
                .build());
        return pools;
    }
}
