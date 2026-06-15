package com.nari.cap.trigger.http.model;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.nari.cap.domain.prometheus.adapter.repository.IPromMetricLibRepository;
import com.nari.cap.domain.prometheus.adapter.repository.IPrometheusRepository;
import com.nari.cap.domain.prometheus.model.entity.PromMetricLibEntity;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusRangeQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;
import com.nari.cap.domain.prometheus.service.PrometheusService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@Primary
@RequiredArgsConstructor
public class ModelDailyTrendServiceImpl
        extends ServiceImpl<ModelDailyTrendMapper, ModelDailyTrend>
        implements IModelDailyTrendService {

    private final ModelDailyTrendMapper modelDailyTrendMapper;

    @Resource
    private PrometheusService prometheusService;

    @Resource
    private IPromMetricLibRepository promMetricLibRepository;

    @Resource
    private IPrometheusRepository prometheusRepository;

    /** 默认region，用于查询prom_metric_lib中的指标配置 */
    private static final String REGION_ALL = "model_all";

    // ===== 指标名称常量（需与 prom_metric_lib.metric_name 一致，region='model_all'）=====

    /** 模型调用总次数（counter），对应 hq_metric_code=MDL_INVOKE_TOTAL */
    private static final String METRIC_INVOCATION = "model_invocation_total";

    /** Token 总量（输入+输出）（counter），对应 hq_metric_code=MDL_TOKEN_TOTAL */
    private static final String METRIC_TOKEN = "model_token_total";

    /** 输入 Token 量（counter），对应 hq_metric_code=MDL_INPUT_TOKEN */
    private static final String METRIC_INPUT_TOKEN = "model_input_token_total";

    /** 输出 Token 量（counter），对应 hq_metric_code=MDL_OUTPUT_TOKEN */
    private static final String METRIC_OUTPUT_TOKEN = "model_output_token_total";

    /** 调用成功率 %（gauge），对应 hq_metric_code=MDL_SUCCESS_RATE */
    private static final String METRIC_SUCCESS_RATE = "model_success_rate";

    /** 模型并发数（gauge），对应 hq_metric_code=MDL_CONCURRENCY */
    private static final String METRIC_CONCURRENCY = "model_concurrency";

    /** 首 Token 延迟 ms（gauge），对应 hq_metric_code=MDL_TTFT */
    private static final String METRIC_TTFT = "model_ttft";

    /** 每输出 Token 耗时 ms/token（gauge），对应 hq_metric_code=MDL_TPOT */
    private static final String METRIC_TPOT = "model_tpot";

    /** 所有模型指标的汇总列表，用于批量瞬时查询 */
    private static final List<String> ALL_MODEL_METRICS = Arrays.asList(
            METRIC_INVOCATION, METRIC_TOKEN, METRIC_INPUT_TOKEN, METRIC_OUTPUT_TOKEN,
            METRIC_SUCCESS_RATE, METRIC_CONCURRENCY, METRIC_TTFT, METRIC_TPOT
    );

    // ==================== 1. getModelStats（瞬时查询）====================

    @Override
    public ModelStatsVO getModelStats(String provinceCode, LocalDate startDate, LocalDate endDate) {
        ModelStatsVO vmStats = tryGetModelStatsFromTsdb(provinceCode, startDate, endDate);
        if (vmStats != null) {
            log.info("getModelStats: 使用时序库数据, province={}, start={}, end={}", provinceCode, startDate, endDate);
            return vmStats;
        }
        log.info("getModelStats: 时序库无数据，回退DB, province={}, start={}, end={}", provinceCode, startDate, endDate);
        return getModelStatsFromDb(provinceCode, startDate, endDate);
    }

    private ModelStatsVO getModelStatsFromDb(String provinceCode, LocalDate startDate, LocalDate endDate) {
        ModelStatsVO stats = modelDailyTrendMapper.getModelStats(provinceCode, startDate, endDate);
        if (stats == null) {
            stats = ModelStatsVO.builder().build();
        }
        LocalDate lastWeekStart = startDate.minusDays(7);
        LocalDate lastWeekEnd = endDate.minusDays(7);
        Long lastWeekTotal = modelDailyTrendMapper.getLastWeekTotalInvocations(provinceCode, lastWeekStart, lastWeekEnd);
        Long currentTotal = stats.getTotalInvocationsActual();
        if (currentTotal != null && currentTotal > 0 && lastWeekTotal != null && lastWeekTotal > 0) {
            stats.setInvocationWeekOverWeek(BigDecimal.valueOf(
                    (currentTotal - lastWeekTotal) * 100.0 / lastWeekTotal
            ).setScale(1, RoundingMode.HALF_UP));
        } else if (currentTotal != null && currentTotal > 0 && (lastWeekTotal == null || lastWeekTotal == 0)) {
            stats.setInvocationWeekOverWeek(BigDecimal.valueOf(100));
        } else {
            stats.setInvocationWeekOverWeek(BigDecimal.ZERO);
        }
        setDefaultValues(stats);
        return stats;
    }

    private ModelStatsVO tryGetModelStatsFromTsdb(String provinceCode, LocalDate startDate, LocalDate endDate) {
        try {
            Map<String, String> variables = buildProvinceVariables(provinceCode);
            String time = endDate.toString();

            Map<String, PrometheusResultVO> metricResults = batchInstantQuery(ALL_MODEL_METRICS, time, variables);
            if (metricResults.isEmpty()) return null;

            List<Map<String, Object>> allItems = new ArrayList<>();
            for (PrometheusResultVO vo : metricResults.values()) {
                if (vo.getResult() != null) allItems.addAll(vo.getResult());
            }
            if (allItems.isEmpty()) return null;

            Set<String> modelTypes = new HashSet<>();
            Set<String> modelCategories = new HashSet<>();
            for (Map<String, Object> item : allItems) {
                @SuppressWarnings("unchecked")
                Map<String, Object> metric = (Map<String, Object>) item.get("metric");
                if (metric == null) continue;
                String mt = toStringVal(metric.get("model_type"));
                String mc = toStringVal(metric.get("model_category"));
                if (mt != null && !mt.isEmpty()) modelTypes.add(mt);
                if (mc != null && !mc.isEmpty()) modelCategories.add(mc);
            }

            long totalInv = sumInstantValues(metricResults, METRIC_INVOCATION);
            double totalTok = sumInstantValuesDouble(metricResults, METRIC_TOKEN);
            double inputTok = sumInstantValuesDouble(metricResults, METRIC_INPUT_TOKEN);
            double outputTok = sumInstantValuesDouble(metricResults, METRIC_OUTPUT_TOKEN);
            double avgSr = avgInstantValues(metricResults, METRIC_SUCCESS_RATE);

            long failed = 0L;
            if (avgSr > 0 && totalInv > 0) {
                failed = Math.round(totalInv * (1 - avgSr / 100.0));
            }

            BigDecimal inputRatio = BigDecimal.ZERO;
            BigDecimal outputRatio = BigDecimal.ZERO;
            if (totalTok > 0) {
                inputRatio = BigDecimal.valueOf(inputTok / totalTok * 100).setScale(1, RoundingMode.HALF_UP);
                outputRatio = BigDecimal.valueOf(outputTok / totalTok * 100).setScale(1, RoundingMode.HALF_UP);
            }

            ModelStatsVO stats = ModelStatsVO.builder()
                    .modelCount(modelTypes.size())
                    .modelCategoryCount(modelCategories.size())
                    .totalInvocationsActual(totalInv)
                    .totalInvocations(BigDecimal.valueOf(totalInv).divide(BigDecimal.valueOf(10000), 3, RoundingMode.HALF_UP))
                    .totalTokens(BigDecimal.valueOf(totalTok).setScale(1, RoundingMode.HALF_UP))
                    .inputTokens(BigDecimal.valueOf(inputTok).setScale(1, RoundingMode.HALF_UP))
                    .inputTokensRatio(inputRatio)
                    .outputTokens(BigDecimal.valueOf(outputTok).setScale(1, RoundingMode.HALF_UP))
                    .outputTokensRatio(outputRatio)
                    .successRate(BigDecimal.valueOf(avgSr).setScale(2, RoundingMode.HALF_UP))
                    .failedRequests(BigDecimal.valueOf(failed).divide(BigDecimal.valueOf(10000), 1, RoundingMode.HALF_UP))
                    .build();

            LocalDate lastWeekStart = startDate.minusDays(7);
            LocalDate lastWeekEnd = endDate.minusDays(7);
            Long lastWeekTotal = modelDailyTrendMapper.getLastWeekTotalInvocations(provinceCode, lastWeekStart, lastWeekEnd);
            Long currentTotal = stats.getTotalInvocationsActual();
            if (currentTotal != null && currentTotal > 0 && lastWeekTotal != null && lastWeekTotal > 0) {
                stats.setInvocationWeekOverWeek(BigDecimal.valueOf(
                        (currentTotal - lastWeekTotal) * 100.0 / lastWeekTotal
                ).setScale(1, RoundingMode.HALF_UP));
            } else if (currentTotal != null && currentTotal > 0 && (lastWeekTotal == null || lastWeekTotal == 0)) {
                stats.setInvocationWeekOverWeek(BigDecimal.valueOf(100));
            } else {
                stats.setInvocationWeekOverWeek(BigDecimal.ZERO);
            }

            setDefaultValues(stats);
            return stats;
        } catch (Exception e) {
            log.warn("tryGetModelStatsFromTsdb 异常", e);
            return null;
        }
    }

    // ==================== 2. getModelDetailStats（区间查询）====================

    @Override
    public List<ModelDetailStatsVO> getModelDetailStats(String provinceCode, String modelType,
                                                        LocalDate startDate, LocalDate endDate) {
        List<ModelDetailStatsVO> tsdbResult = tryGetModelDetailStatsFromTsdb(provinceCode, modelType, startDate, endDate);
        if (tsdbResult != null && !tsdbResult.isEmpty()) {
            log.info("getModelDetailStats: 使用时序库数据, province={}, modelType={}", provinceCode, modelType);
            return tsdbResult;
        }
        log.info("getModelDetailStats: 时序库无数据，回退DB, province={}, modelType={}", provinceCode, modelType);
        String finalModelType = (modelType == null || modelType.trim().isEmpty()) ? null : modelType;
        return modelDailyTrendMapper.getModelDetailStats(provinceCode, finalModelType, startDate, endDate);
    }

    private List<ModelDetailStatsVO> tryGetModelDetailStatsFromTsdb(String provinceCode, String modelType,
                                                                     LocalDate startDate, LocalDate endDate) {
        try {
            Map<String, String> variables = buildProvinceVariables(provinceCode);
            if (modelType != null && !modelType.trim().isEmpty()) {
                variables.put("model_type", modelType);
            }
            String start = startDate.toString();
            String end = endDate.toString();
            String step = "1d";

            List<String> metrics = Arrays.asList(METRIC_INVOCATION, METRIC_TOKEN, METRIC_INPUT_TOKEN,
                    METRIC_OUTPUT_TOKEN, METRIC_SUCCESS_RATE, METRIC_CONCURRENCY, METRIC_TTFT, METRIC_TPOT);
            Map<String, PrometheusResultVO> metricResults = batchRangeQuery(metrics, start, end, step, variables);
            if (metricResults.isEmpty()) return null;

            // 按 model_type + stat_date 构建 VO
            Map<String, ModelDetailStatsVO> detailMap = new LinkedHashMap<>();
            for (Map.Entry<String, PrometheusResultVO> entry : metricResults.entrySet()) {
                String metricName = entry.getKey();
                PrometheusResultVO vo = entry.getValue();
                if (vo == null || vo.getResult() == null) continue;

                for (Map<String, Object> item : vo.getResult()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> metric = (Map<String, Object>) item.get("metric");
                    if (metric == null) continue;
                    String mtRaw = toStringVal(metric.get("model_type"));
                    String mcRaw = toStringVal(metric.get("model_category"));
                    final String mt = (mtRaw != null && !mtRaw.isEmpty()) ? mtRaw : "unknown";
                    final String mc = (mcRaw != null && !mcRaw.isEmpty()) ? mcRaw : "unknown";

                    // 区间查询 values 是 [[ts, "val"], ...]，遍历每个时间点
                    Object valsObj = item.get("values");
                    if (!(valsObj instanceof List)) continue;
                    List<?> timePoints = (List<?>) valsObj;
                    for (Object tp : timePoints) {
                        if (!(tp instanceof List)) continue;
                        List<?> pair = (List<?>) tp;
                        if (pair.size() < 2) continue;
                        long ts = parseLong(pair.get(0)); // 秒级时间戳
                        double val = parseDouble(pair.get(1));
                        LocalDate date = epochSecondToLocalDate(ts);
                        if (date == null) continue;

                        String key = mt + "|" + date;
                        ModelDetailStatsVO detail = detailMap.computeIfAbsent(key, k -> {
                            ModelDetailStatsVO v = new ModelDetailStatsVO();
                            v.setModelType(mt);
                            v.setModelCategory(mc);
                            v.setStatDate(date);
                            v.setTotalInvocations(BigDecimal.ZERO);
                            v.setTotalTokens(BigDecimal.ZERO);
                            v.setInputTokens(BigDecimal.ZERO);
                            v.setOutputTokens(BigDecimal.ZERO);
                            v.setSuccessRate(BigDecimal.ZERO);
                            v.setModelConcurrency(BigDecimal.ZERO);
                            v.setTtft(BigDecimal.ZERO);
                            v.setTpot(BigDecimal.ZERO);
                            return v;
                        });

                        switch (metricName) {
                            case METRIC_INVOCATION:
                                detail.setTotalInvocations(BigDecimal.valueOf(val)
                                        .divide(BigDecimal.valueOf(10000), 0, RoundingMode.HALF_UP));
                                break;
                            case METRIC_TOKEN:
                                detail.setTotalTokens(BigDecimal.valueOf(val).setScale(1, RoundingMode.HALF_UP));
                                break;
                            case METRIC_INPUT_TOKEN:
                                detail.setInputTokens(BigDecimal.valueOf(val).setScale(1, RoundingMode.HALF_UP));
                                break;
                            case METRIC_OUTPUT_TOKEN:
                                detail.setOutputTokens(BigDecimal.valueOf(val).setScale(1, RoundingMode.HALF_UP));
                                break;
                            case METRIC_SUCCESS_RATE:
                                detail.setSuccessRate(BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP));
                                break;
                            case METRIC_CONCURRENCY:
                                detail.setModelConcurrency(BigDecimal.valueOf(val).setScale(0, RoundingMode.HALF_UP));
                                break;
                            case METRIC_TTFT:
                                detail.setTtft(BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP));
                                break;
                            case METRIC_TPOT:
                                detail.setTpot(BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP));
                                break;
                        }
                    }
                }
            }
            return new ArrayList<>(detailMap.values());
        } catch (Exception e) {
            log.warn("tryGetModelDetailStatsFromTsdb 异常", e);
            return null;
        }
    }

    // ==================== 3. getProvinceTokenStats（瞬时查询）====================

    @Override
    public List<ProvinceTokenStatsVO> getProvinceTokenStats(LocalDate startDate, LocalDate endDate) {
        List<ProvinceTokenStatsVO> tsdbResult = tryGetProvinceTokenStatsFromTsdb(startDate, endDate);
        if (tsdbResult != null && !tsdbResult.isEmpty()) {
            log.info("getProvinceTokenStats: 使用时序库数据");
            return tsdbResult;
        }
        log.info("getProvinceTokenStats: 时序库无数据，回退DB");
        return modelDailyTrendMapper.getProvinceTokenStats(startDate, endDate);
    }

    private List<ProvinceTokenStatsVO> tryGetProvinceTokenStatsFromTsdb(LocalDate startDate, LocalDate endDate) {
        try {
            Map<String, String> variables = new HashMap<>();
            String time = endDate.toString();
            List<String> metrics = Arrays.asList(METRIC_TOKEN, METRIC_INPUT_TOKEN, METRIC_OUTPUT_TOKEN);
            Map<String, PrometheusResultVO> metricResults = batchInstantQuery(metrics, time, variables);
            if (metricResults.isEmpty()) return null;

            Map<String, ProvinceTokenStatsVO> provinceMap = new LinkedHashMap<>();
            for (Map.Entry<String, PrometheusResultVO> entry : metricResults.entrySet()) {
                String metricName = entry.getKey();
                PrometheusResultVO vo = entry.getValue();
                if (vo == null || vo.getResult() == null) continue;
                for (Map<String, Object> item : vo.getResult()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> metric = (Map<String, Object>) item.get("metric");
                    if (metric == null) continue;
                    String provCodeRaw = toStringVal(metric.get("province"));
                    final String provCode = (provCodeRaw != null && !provCodeRaw.isEmpty()) ? provCodeRaw : "unknown";

                    ProvinceTokenStatsVO stats = provinceMap.computeIfAbsent(provCode, k -> {
                        ProvinceTokenStatsVO v = new ProvinceTokenStatsVO();
                        v.setProvinceCode(k);
                        v.setProvinceName(k);
                        v.setTotalTokens(BigDecimal.ZERO);
                        v.setInputTokens(BigDecimal.ZERO);
                        v.setOutputTokens(BigDecimal.ZERO);
                        v.setInputRatio(BigDecimal.ZERO);
                        v.setOutputRatio(BigDecimal.ZERO);
                        return v;
                    });

                    double val = getInstantValue(item);
                    switch (metricName) {
                        case METRIC_TOKEN:
                            stats.setTotalTokens(BigDecimal.valueOf(val).setScale(1, RoundingMode.HALF_UP));
                            break;
                        case METRIC_INPUT_TOKEN:
                            stats.setInputTokens(BigDecimal.valueOf(val).setScale(1, RoundingMode.HALF_UP));
                            break;
                        case METRIC_OUTPUT_TOKEN:
                            stats.setOutputTokens(BigDecimal.valueOf(val).setScale(1, RoundingMode.HALF_UP));
                            break;
                    }
                }
            }
            for (ProvinceTokenStatsVO s : provinceMap.values()) {
                BigDecimal total = s.getTotalTokens();
                if (total != null && total.compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal input = s.getInputTokens() != null ? s.getInputTokens() : BigDecimal.ZERO;
                    BigDecimal output = s.getOutputTokens() != null ? s.getOutputTokens() : BigDecimal.ZERO;
                    s.setInputRatio(input.divide(total, 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP));
                    s.setOutputRatio(output.divide(total, 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP));
                }
            }
            return new ArrayList<>(provinceMap.values());
        } catch (Exception e) {
            log.warn("tryGetProvinceTokenStatsFromTsdb 异常", e);
            return null;
        }
    }

    // ==================== 4. getModelCategoryTypeRatio（瞬时查询）====================

    @Override
    public List<ModelCategoryTypeRatioVO> getModelCategoryTypeRatio(String provinceCode,
                                                                    LocalDate startDate,
                                                                    LocalDate endDate) {
        List<ModelCategoryTypeRatioVO> tsdbResult = tryGetModelCategoryTypeRatioFromTsdb(provinceCode, startDate, endDate);
        if (tsdbResult != null && !tsdbResult.isEmpty()) {
            log.info("getModelCategoryTypeRatio: 使用时序库数据, province={}", provinceCode);
            return tsdbResult;
        }
        log.info("getModelCategoryTypeRatio: 时序库无数据，回退DB, province={}", provinceCode);
        return modelDailyTrendMapper.getModelCategoryTypeRatio(provinceCode, startDate, endDate);
    }

    private List<ModelCategoryTypeRatioVO> tryGetModelCategoryTypeRatioFromTsdb(String provinceCode,
                                                                                 LocalDate startDate,
                                                                                 LocalDate endDate) {
        try {
            Map<String, String> variables = buildProvinceVariables(provinceCode);
            String time = endDate.toString();
            Map<String, PrometheusResultVO> metricResults = batchInstantQuery(
                    Collections.singletonList(METRIC_INVOCATION), time, variables);
            if (metricResults.isEmpty()) return null;

            Map<String, Set<String>> categoryTypes = new LinkedHashMap<>();
            for (PrometheusResultVO vo : metricResults.values()) {
                if (vo == null || vo.getResult() == null) continue;
                for (Map<String, Object> item : vo.getResult()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> metric = (Map<String, Object>) item.get("metric");
                    if (metric == null) continue;
                    String mcRaw = toStringVal(metric.get("model_category"));
                    String mtRaw = toStringVal(metric.get("model_type"));
                    final String mc = (mcRaw != null && !mcRaw.isEmpty()) ? mcRaw : "unknown";
                    final String mt = (mtRaw != null && !mtRaw.isEmpty()) ? mtRaw : "unknown";
                    categoryTypes.computeIfAbsent(mc, k -> new HashSet<>()).add(mt);
                }
            }
            if (categoryTypes.isEmpty()) return null;

            int totalTypes = categoryTypes.values().stream().mapToInt(Set::size).sum();
            List<ModelCategoryTypeRatioVO> result = new ArrayList<>();
            for (Map.Entry<String, Set<String>> entry : categoryTypes.entrySet()) {
                int count = entry.getValue().size();
                double pct = totalTypes > 0 ? (double) count / totalTypes * 100 : 0;
                result.add(ModelCategoryTypeRatioVO.builder()
                        .modelCategory(entry.getKey())
                        .modelTypeCount(count)
                        .modelTypePercentage(Math.round(pct * 100.0) / 100.0)
                        .build());
            }
            return result;
        } catch (Exception e) {
            log.warn("tryGetModelCategoryTypeRatioFromTsdb 异常", e);
            return null;
        }
    }

    // ==================== 5. getModelCallDetail（瞬时查询）====================

    @Override
    public List<ModelCallDetailVO> getModelCallDetail(String provinceCode,
                                                      LocalDate startDate,
                                                      LocalDate endDate) {
        List<ModelCallDetailVO> tsdbResult = tryGetModelCallDetailFromTsdb(provinceCode, startDate, endDate);
        if (tsdbResult != null && !tsdbResult.isEmpty()) {
            log.info("getModelCallDetail: 使用时序库数据, province={}", provinceCode);
            return tsdbResult;
        }
        log.info("getModelCallDetail: 时序库无数据，回退DB, province={}", provinceCode);
        return modelDailyTrendMapper.getModelCallDetail(provinceCode, startDate, endDate);
    }

    private List<ModelCallDetailVO> tryGetModelCallDetailFromTsdb(String provinceCode,
                                                                   LocalDate startDate,
                                                                   LocalDate endDate) {
        try {
            Map<String, String> variables = buildProvinceVariables(provinceCode);
            String time = endDate.toString();
            List<String> metrics = Arrays.asList(METRIC_INVOCATION, METRIC_TOKEN, METRIC_SUCCESS_RATE);
            Map<String, PrometheusResultVO> metricResults = batchInstantQuery(metrics, time, variables);
            if (metricResults.isEmpty()) return null;

            Map<String, ModelCallDetailVO> detailMap = new LinkedHashMap<>();
            for (Map.Entry<String, PrometheusResultVO> entry : metricResults.entrySet()) {
                String metricName = entry.getKey();
                PrometheusResultVO vo = entry.getValue();
                if (vo == null || vo.getResult() == null) continue;
                for (Map<String, Object> item : vo.getResult()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> metric = (Map<String, Object>) item.get("metric");
                    if (metric == null) continue;
                    String mtRaw = toStringVal(metric.get("model_type"));
                    String mcRaw = toStringVal(metric.get("model_category"));
                    final String mt = (mtRaw != null && !mtRaw.isEmpty()) ? mtRaw : "unknown";
                    final String mc = (mcRaw != null && !mcRaw.isEmpty()) ? mcRaw : null;

                    String key = mt + "|" + (mc != null ? mc : "");
                    ModelCallDetailVO detail = detailMap.computeIfAbsent(key, k -> {
                        ModelCallDetailVO v = new ModelCallDetailVO();
                        v.setModelType(mt);
                        v.setModelCategory(mc);
                        v.setTotalInvocations(0L);
                        v.setTotalTokens(BigDecimal.ZERO);
                        v.setSuccessRate(BigDecimal.ZERO);
                        return v;
                    });

                    double val = getInstantValue(item);
                    switch (metricName) {
                        case METRIC_INVOCATION:
                            detail.setTotalInvocations((long) val);
                            break;
                        case METRIC_TOKEN:
                            detail.setTotalTokens(BigDecimal.valueOf(val).setScale(1, RoundingMode.HALF_UP));
                            break;
                        case METRIC_SUCCESS_RATE:
                            detail.setSuccessRate(BigDecimal.valueOf(val).setScale(2, RoundingMode.HALF_UP));
                            break;
                    }
                }
            }
            return new ArrayList<>(detailMap.values());
        } catch (Exception e) {
            log.warn("tryGetModelCallDetailFromTsdb 异常", e);
            return null;
        }
    }

    // ==================== 6. getModelTypeList（瞬时查询）====================

    @Override
    public List<ModelTypeVO> getModelTypeList(String provinceCode,
                                              LocalDate startDate,
                                              LocalDate endDate) {
        List<ModelTypeVO> tsdbResult = tryGetModelTypeListFromTsdb(provinceCode, startDate, endDate);
        if (tsdbResult != null && !tsdbResult.isEmpty()) {
            log.info("getModelTypeList: 使用时序库数据, province={}", provinceCode);
            return tsdbResult;
        }
        log.info("getModelTypeList: 时序库无数据，回退DB, province={}", provinceCode);
        return modelDailyTrendMapper.getModelTypeList(provinceCode, startDate, endDate);
    }

    private List<ModelTypeVO> tryGetModelTypeListFromTsdb(String provinceCode,
                                                           LocalDate startDate,
                                                           LocalDate endDate) {
        try {
            Map<String, String> variables = buildProvinceVariables(provinceCode);
            String time = endDate.toString();
            Map<String, PrometheusResultVO> metricResults = batchInstantQuery(
                    Collections.singletonList(METRIC_INVOCATION), time, variables);
            if (metricResults.isEmpty()) return null;

            Set<String> modelTypes = new LinkedHashSet<>();
            for (PrometheusResultVO vo : metricResults.values()) {
                if (vo == null || vo.getResult() == null) continue;
                for (Map<String, Object> item : vo.getResult()) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> metric = (Map<String, Object>) item.get("metric");
                    if (metric == null) continue;
                    String mt = toStringVal(metric.get("model_type"));
                    if (mt != null && !mt.trim().isEmpty()) {
                        modelTypes.add(mt);
                    }
                }
            }
            return modelTypes.stream()
                    .map(mt -> { ModelTypeVO v = new ModelTypeVO(); v.setModelType(mt); return v; })
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("tryGetModelTypeListFromTsdb 异常", e);
            return null;
        }
    }

    // ==================== 通用：瞬时查询（VM → Prometheus 二级回退）====================

    /**
     * 批量瞬时查询：逐个指标先从 VictoriaMetrics 查，查不到再从 Prometheus 查。
     */
    private Map<String, PrometheusResultVO> batchInstantQuery(List<String> metricNames,
                                                               String time,
                                                               Map<String, String> variables) {
        List<PromMetricLibEntity> entities = promMetricLibRepository
                .queryByRegionAndMetricNames(REGION_ALL, metricNames);
        if (entities.isEmpty()) {
            log.warn("batchInstantQuery: prom_metric_lib 未匹配, metricNames={}", metricNames);
            return Collections.emptyMap();
        }
        Map<String, PrometheusResultVO> resultMap = new LinkedHashMap<>();
        for (PromMetricLibEntity entity : entities) {
            PrometheusResultVO vo = instantQuery(entity, time, variables);
            if (vo != null && vo.getResult() != null && !vo.getResult().isEmpty()) {
                resultMap.put(entity.getMetricName(), vo);
            }
        }
        return resultMap;
    }

    /**
     * 单指标瞬时查询：VM → Prometheus 依次尝试。
     */
    private PrometheusResultVO instantQuery(PromMetricLibEntity entity, String time,
                                             Map<String, String> variables) {
        String promql = prometheusService.resolvePromqlVariables(entity.getPromql(), variables);
        PrometheusQueryVO queryVO = PrometheusQueryVO.builder().query(promql).time(time).build();

        // 1) VictoriaMetrics
        try {
            PrometheusResultVO vo = prometheusRepository.queryVictoriaMetrics(queryVO);
            if (isValidResult(vo)) {
                log.debug("instantQuery VM成功: metric={}", entity.getMetricName());
                return vo;
            }
        } catch (Exception e) {
            log.warn("instantQuery VM异常: metric={}", entity.getMetricName(), e);
        }

//        // 2) Prometheus
//        try {
//            PrometheusResultVO vo = prometheusRepository.query(queryVO);
//            if (isValidResult(vo)) {
//                log.debug("instantQuery Prometheus成功: metric={}", entity.getMetricName());
//                return vo;
//            }
//        } catch (Exception e) {
//            log.warn("instantQuery Prometheus异常: metric={}", entity.getMetricName(), e);
//        }

        log.debug("instantQuery 均无数据: metric={}", entity.getMetricName());
        return null;
    }

    // ==================== 通用：区间查询（VM → Prometheus 二级回退）====================

    /**
     * 批量区间查询：逐个指标先从 VictoriaMetrics 查，查不到再从 Prometheus 查。
     */
    private Map<String, PrometheusResultVO> batchRangeQuery(List<String> metricNames,
                                                             String start, String end, String step,
                                                             Map<String, String> variables) {
        List<PromMetricLibEntity> entities = promMetricLibRepository
                .queryByRegionAndMetricNames(REGION_ALL, metricNames);
        if (entities.isEmpty()) {
            log.warn("batchRangeQuery: prom_metric_lib 未匹配, metricNames={}", metricNames);
            return Collections.emptyMap();
        }
        Map<String, PrometheusResultVO> resultMap = new LinkedHashMap<>();
        for (PromMetricLibEntity entity : entities) {
            PrometheusResultVO vo = rangeQuery(entity, start, end, step, variables);
            if (vo != null && vo.getResult() != null && !vo.getResult().isEmpty()) {
                resultMap.put(entity.getMetricName(), vo);
            }
        }
        return resultMap;
    }

    /**
     * 单指标区间查询：VM → Prometheus 依次尝试。
     */
    private PrometheusResultVO rangeQuery(PromMetricLibEntity entity, String start, String end,
                                           String step, Map<String, String> variables) {
        String promql = prometheusService.resolvePromqlVariables(entity.getPromql(), variables);
        PrometheusRangeQueryVO rangeVO = PrometheusRangeQueryVO.builder()
                .query(promql).start(start).end(end).step(step).build();

        // 1) VictoriaMetrics
        try {
            PrometheusResultVO vo = prometheusRepository.queryRangeVictoriaMetrics(rangeVO);
            if (isValidResult(vo)) {
                log.debug("rangeQuery VM成功: metric={}", entity.getMetricName());
                return vo;
            }
        } catch (Exception e) {
            log.warn("rangeQuery VM异常: metric={}", entity.getMetricName(), e);
        }

        // 2) Prometheus
//        try {
//            PrometheusResultVO vo = prometheusRepository.queryRange(rangeVO);
//            if (isValidResult(vo)) {
//                log.debug("rangeQuery Prometheus成功: metric={}", entity.getMetricName());
//                return vo;
//            }
//        } catch (Exception e) {
//            log.warn("rangeQuery Prometheus异常: metric={}", entity.getMetricName(), e);
//        }

        log.debug("rangeQuery 均无数据: metric={}", entity.getMetricName());
        return null;
    }

    // ==================== 结果解析辅助 ====================

    /** 瞬时查询：从 item 中取 value 字段（Prometheus 格式 [ts, "val"]）*/
    private double getInstantValue(Map<String, Object> item) {
        Object v = item.get("value");
        if (v instanceof List) {
            List<?> pair = (List<?>) v;
            if (pair.size() >= 2) return parseDouble(pair.get(1));
        }
        return 0;
    }

    /** 瞬时查询结果中某指标全部 value 求和（long） */
    private long sumInstantValues(Map<String, PrometheusResultVO> results, String metricName) {
        PrometheusResultVO vo = results.get(metricName);
        if (vo == null || vo.getResult() == null) return 0L;
        long sum = 0L;
        for (Map<String, Object> item : vo.getResult()) {
            sum += (long) getInstantValue(item);
        }
        return sum;
    }

    /** 瞬时查询结果中某指标全部 value 求和（double） */
    private double sumInstantValuesDouble(Map<String, PrometheusResultVO> results, String metricName) {
        PrometheusResultVO vo = results.get(metricName);
        if (vo == null || vo.getResult() == null) return 0.0;
        double sum = 0.0;
        for (Map<String, Object> item : vo.getResult()) {
            sum += getInstantValue(item);
        }
        return sum;
    }

    /** 瞬时查询结果中某指标全部 value 求平均 */
    private double avgInstantValues(Map<String, PrometheusResultVO> results, String metricName) {
        PrometheusResultVO vo = results.get(metricName);
        if (vo == null || vo.getResult() == null || vo.getResult().isEmpty()) return 0.0;
        double sum = 0.0;
        for (Map<String, Object> item : vo.getResult()) {
            sum += getInstantValue(item);
        }
        return sum / vo.getResult().size();
    }

    private boolean isValidResult(PrometheusResultVO vo) {
        return vo != null && "success".equals(vo.getStatus())
                && vo.getResult() != null && !vo.getResult().isEmpty();
    }

    private String toStringVal(Object v) {
        return v != null ? String.valueOf(v) : null;
    }

    private double parseDouble(Object value) {
        if (value instanceof Number) return ((Number) value).doubleValue();
        try { return Double.parseDouble(String.valueOf(value)); }
        catch (NumberFormatException e) { return 0.0; }
    }

    private long parseLong(Object value) {
        if (value instanceof Number) return ((Number) value).longValue();
        try { return new BigDecimal(String.valueOf(value)).longValue(); }
        catch (NumberFormatException e) { return 0L; }
    }

    /** 秒级时间戳 → LocalDate (UTC) */
    private LocalDate epochSecondToLocalDate(long epochSecond) {
        try {
            return LocalDate.ofEpochDay(epochSecond / 86400);
        } catch (Exception e) {
            return null;
        }
    }

    // ==================== 通用工具 ====================

    private Map<String, String> buildProvinceVariables(String provinceCode) {
        Map<String, String> variables = new HashMap<>();
        if (provinceCode != null && !provinceCode.isEmpty() && !"1".equals(provinceCode)) {
            variables.put("province", provinceCode);
        }
        return variables;
    }

    private void setDefaultValues(ModelStatsVO stats) {
        if (stats.getModelCount() == null) stats.setModelCount(0);
        if (stats.getModelCategoryCount() == null) stats.setModelCategoryCount(0);
        if (stats.getTotalInvocationsActual() == null) stats.setTotalInvocationsActual(0L);
        if (stats.getTotalInvocations() == null) stats.setTotalInvocations(BigDecimal.ZERO);
        if (stats.getTotalTokens() == null) stats.setTotalTokens(BigDecimal.ZERO);
        if (stats.getInputTokens() == null) stats.setInputTokens(BigDecimal.ZERO);
        if (stats.getInputTokensRatio() == null) stats.setInputTokensRatio(BigDecimal.ZERO);
        if (stats.getOutputTokens() == null) stats.setOutputTokens(BigDecimal.ZERO);
        if (stats.getOutputTokensRatio() == null) stats.setOutputTokensRatio(BigDecimal.ZERO);
        if (stats.getSuccessRate() == null) stats.setSuccessRate(BigDecimal.ZERO);
        if (stats.getFailedRequests() == null) stats.setFailedRequests(BigDecimal.ZERO);
    }
}
