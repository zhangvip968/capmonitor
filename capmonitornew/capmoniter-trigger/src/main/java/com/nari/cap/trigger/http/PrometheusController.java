package com.nari.cap.trigger.http;

import com.nari.cap.domain.job.service.MetricsCollectService;
import com.nari.cap.domain.metric.model.entity.PromMetricLib;
import com.nari.cap.domain.prometheus.model.valobj.*;
import com.nari.cap.domain.prometheus.service.PrometheusService;
import com.nari.cap.types.common.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * Prometheus指标查询与推送控制器
 * <p>
 * 提供以下HTTP接口：
 * <ul>
 *   <li>POST /api/v1/prometheus/instant - 即时查询（原始数据，不做指标名/标签名替换）</li>
 *   <li>POST /api/v1/prometheus/range - 区间查询（原始数据，不做指标名/标签名替换）</li>
 *   <li>POST /api/v1/prometheus/queryWithTransform - 带指标名/标签名替换和PromQL变量替换的即时查询（单指标）</li>
 *   <li>POST /api/v1/prometheus/queryAllWithTransform - 根据区域查询所有启用指标的转换后数据</li>
 *   <li>POST /api/v1/prometheus/queryWithTransformAndPush - 查询单指标转换后数据并推送到VictoriaMetrics</li>
 *   <li>POST /api/v1/prometheus/queryAllWithTransformAndPush - 查询区域所有指标转换后数据并推送到VictoriaMetrics</li>
 *   <li>POST /api/v1/prometheus/pushMetric - 推送单个指标到VictoriaMetrics</li>
 *   <li>POST /api/v1/prometheus/pushAllMetrics - 批量推送所有启用指标到VictoriaMetrics</li>
 * </ul>
 *
 * @see com.nari.cap.domain.prometheus.service.PrometheusService
 */
@Tag(name = "Prometheus指标查询与推送", description = "Prometheus/VictoriaMetrics 指标即时查询、区间查询、指标名/标签名替换、数据推送等接口")
@RestController
@RequestMapping("/cap/api/v1/prometheus")
@Slf4j
public class PrometheusController {

    @Resource
    private PrometheusService prometheusService;

    @Resource
    private MetricsCollectService metricsCollectService;

    // 常量定义：秒/天、环比固定偏移7天
    private static final long SEC_PER_DAY = 86400L;
    private static final long COMPARE_OFFSET_DAY = 7L;
    private static final long COMPARE_OFFSET_SEC = COMPARE_OFFSET_DAY * SEC_PER_DAY;
    /**
     * 触发全量网省真实数据模拟推送到VictoriaMetrics
     * <p>
     * 根据文档真实数据，为27个网省（含全网）生成并推送以下指标：
     * computing_power_total、server_total、ai_card_total、
     * ai_card_power_utilization、ai_card_time_power_utilization、ai_card_memory_utilization
     *
     * @return 触发结果
     */
    @Operation(summary = "全量网省真实数据模拟推送", description = "根据文档真实数据，为27个网省（含全网）生成并推送 computing_power_total、server_total、ai_card_total、ai_card_power_utilization、ai_card_time_power_utilization、ai_card_memory_utilization 等指标到VictoriaMetrics")
    @GetMapping("/mockAllProvincesRealMetrics")
    public Response<String> mockAllProvincesRealMetrics() {
        metricsCollectService.mockAllProvincesRealMetrics();
        return Response.success("全量省份模拟数据推送完成");
    }

    /**
     * 测试接口：全量网省模拟数据推送到Prometheus（Remote Write协议）
     * <p>
     * 与 {@link #mockAllProvincesRealMetrics} 使用完全相同的数据和标签，
     * 区别在于通过 Prometheus Remote Write 协议推送到指定 Prometheus 实例。
     * <p>
     * 推送流程：生成模拟数据 → 构建 WriteRequest → Protobuf序列化 → Snappy压缩 → HTTP POST /api/v1/write
     *
     * @param url Prometheus实例地址（默认 http://10.149.157.101:9090）
     * @return 推送结果
     */
    @Operation(summary = "全量网省数据推送到Prometheus", description = "通过Prometheus Remote Write协议（Protobuf序列化+Snappy压缩），将全量网省模拟数据推送到指定Prometheus实例")
    @GetMapping("/testPushToPrometheus")
    public Response<String> testPushToPrometheus(
            @Parameter(description = "Prometheus实例地址", example = "http://10.149.157.101:9090")
            @RequestParam(value = "url", defaultValue = "http://10.149.157.101:9090") String url) {
        log.info("测试推送全量省份数据到Prometheus, url={}", url);
        metricsCollectService.mockAllProvincesRealMetricsToPrometheus(false, url);
        return Response.success("全量省份数据推送到Prometheus完成, url=" + url);
    }

    /**
     * 即时查询Prometheus指标数据
     * <p>
     * 查询指定指标在某一时间点的采样值，不做指标名/标签名替换。
     *
     * @param request 查询参数，包含metricName、regionCode和可选的time
     * @return 采样结果
     */
    @Operation(summary = "即时查询", description = "查询指定Prometheus指标在某一时间点的采样值，不做指标名/标签名替换。需传入 metricName、regionCode 和可选的 time")
    @PostMapping("/instant")
    public Response<MetricsResultVO> instantQuery(@RequestBody PrometheusQueryVO request) {
        MetricsResultVO metricsResultVO = prometheusService.instantQuery(request.getMetricName(), request.getRegionCode(), request.getTime());
        return Response.success(metricsResultVO);
    }

    /**
     * 区间查询Prometheus指标数据
     * <p>
     * 查询指定指标在一段时间范围内的采样值，不做指标名/标签名替换。
     *
     * @param request 区间查询参数
     * @return 采样结果列表
     */
    @Operation(summary = "区间查询", description = "查询指定Prometheus指标在一段时间范围内的采样值，不做指标名/标签名替换。需传入 metricName、regionCode、start、end、step、stepUnit")
    @PostMapping("/range")
    public Response<List<MetricsResultVO>> range(@RequestBody PrometheusRangeQueryVO request) {
        List<MetricsResultVO> metricsResultVOList = prometheusService.rangeQuery(request.getMetricName(), request.getRegionCode(), request.getStart(), request.getEnd(), request.getStep(), request.getStepUnit());
        return Response.success(metricsResultVOList);
    }

    /**
     * 带指标名/标签名替换的即时查询
     * <p>
     * 查询Prometheus数据后，根据 prom_metric_lib 表中配置的 hq_metric_code 和 label_name_map，
     * 替换查询结果中的指标名称和标签名称。
     * <p>
     * 替换规则：
     * <ul>
     *   <li>指标名称：如果有 hq_metric_code，将 __name__ 替换为 hq_metric_code；没有则保留原值</li>
     *   <li>标签名称：根据 label_name_map 将原始标签key替换为中文显示名</li>
     * </ul>
     * <p>
     * PromQL变量替换：
     * <ul>
     *   <li>promql 中的 $cluster、$host_name 等占位符会根据 variables 参数替换为实际值</li>
     *   <li>例如 variables={"cluster":"prod-cluster","host_name":"node1|node2"}</li>
     * </ul>
     *
     * @param request 查询请求参数，包含metricName、region、time和可选的variables
     * @return 替换后的查询结果
     */
    @Operation(summary = "单指标转换查询", description = "查询Prometheus指标后，根据 prom_metric_lib 表配置替换指标名(__name__→hq_metric_code)和标签名(label_key→中文显示名)，并替换PromQL中的 $cluster、$host_name 等变量。需传入 metricName、region，可选 time、variables")
    @PostMapping("/queryWithTransform")
    public Response<PrometheusResultVO> queryWithTransform(@RequestBody QueryWithTransformRequestVO request) {
        // 参数校验
        if (StringUtils.isBlank(request.getMetricName())) {
            return Response.fail("metricName不能为空");
        }
        if (StringUtils.isBlank(request.getRegion())) {
            return Response.fail("region不能为空");
        }
        PrometheusResultVO result = prometheusService.queryWithMetricTransform(
                request.getMetricName(), request.getRegion(), request.getTime(), request.getVariables());
        return Response.success(result);
    }

    /**
     * 根据区域查询所有启用指标的转换后数据
     * <p>
     * 查询指定区域下所有 status=1 的指标配置，
     * 逐一执行 替换PromQL变量→查询Prometheus→替换指标名/标签名 流程，
     * 将所有指标的转换结果合并返回。
     * <p>
     * 每个指标独立查询，某个指标失败不影响其他指标。
     *
     * @param request 查询请求参数，region必填，metricName可选（不传时查询该区域所有指标）
     * @return 合并后的查询结果
     */
    @Operation(summary = "区域全指标转换查询", description = "查询指定区域下所有 status=1 的指标配置，逐一执行 PromQL变量替换→查询Prometheus→替换指标名/标签名，合并返回所有结果。需传入 region，可选 time、variables")
    @PostMapping("/queryAllWithTransform")
    public Response<PrometheusResultVO> queryAllWithTransform(@RequestBody QueryWithTransformRequestVO request) {
        // 参数校验：只需region必填，metricName可选
        if (StringUtils.isBlank(request.getRegion())) {
            return Response.fail("region不能为空");
        }
        PrometheusResultVO result = prometheusService.queryAllMetricsWithTransform(
                request.getRegion(), request.getTime(), request.getVariables());
        return Response.success(result);
    }

    /**
     * 查询单个指标转换后数据并推送到VictoriaMetrics
     * <p>
     * 完整流程：查询指标配置→替换PromQL变量→查询Prometheus→替换指标名/标签名→拼接JSON→推送到VictoriaMetrics
     * <p>
     * 返回转换后的数据和推送结果。
     *
     * @param request 查询请求参数，metricName和region必填，time和variables可选
     * @return 包含转换数据(data)和推送结果(pushSuccess)
     */
    @Operation(summary = "单指标转换查询并推送", description = "查询单指标→替换PromQL变量→查询Prometheus→替换指标名/标签名→拼接JSON→推送到VictoriaMetrics。返回转换后的数据和推送结果。需传入 metricName、region，可选 time、variables")
    @PostMapping("/queryWithTransformAndPush")
    public Response<Map<String, Object>> queryWithTransformAndPush(@RequestBody QueryWithTransformRequestVO request) {
        // 参数校验
        if (StringUtils.isBlank(request.getMetricName())) {
            return Response.fail("metricName不能为空");
        }
        if (StringUtils.isBlank(request.getRegion())) {
            return Response.fail("region不能为空");
        }
        Map<String, Object> result = prometheusService.queryAndPushMetric(
                request.getMetricName(), request.getRegion(), request.getTime(), request.getVariables());
        return Response.success(result);
    }

    /**
     * 根据区域查询所有启用指标转换后数据并推送到VictoriaMetrics
     * <p>
     * 完整流程：查询该区域所有启用指标→逐个替换变量→查询Prometheus→替换指标名/标签名→
     * 合并结果→拼接JSON→推送到VictoriaMetrics
     * <p>
     * 返回转换后的数据、推送结果和统计信息。
     *
     * @param request 查询请求参数，region必填，time和variables可选
     * @return 包含转换数据(data)、推送结果(pushSuccess)和统计信息
     */
    @Operation(summary = "区域全指标转换查询并推送", description = "查询区域所有启用指标→逐个替换变量→查询Prometheus→替换指标名/标签名→合并结果→推送到VictoriaMetrics。返回转换数据、推送结果和统计信息。需传入 region，可选 time、variables")
    @PostMapping("/queryAllWithTransformAndPush")
    public Response<Map<String, Object>> queryAllWithTransformAndPush(@RequestBody QueryWithTransformRequestVO request) {
        // 参数校验：只需region必填
        if (StringUtils.isBlank(request.getRegion())) {
            return Response.fail("region不能为空");
        }
        Map<String, Object> result = prometheusService.queryAllAndPushMetrics(
                request.getRegion(), request.getTime(), request.getVariables());
        return Response.success(result);
    }

    /**
     * 推送单个指标到VictoriaMetrics
     * <p>
     * 完整流程：查询指标配置 → 替换PromQL变量 → 查询Prometheus区间数据 → 替换指标名/标签名 →
     * 拼接VictoriaMetrics JSON行格式 → 推送到 /insert/0/prometheus/api/v1/import
     * <p>
     * @param request 推送请求参数，包含region、metricName、start、end、step和可选的variables
     * @return 推送结果
     */
    @Operation(summary = "推送单指标到VictoriaMetrics", description = "完整流程：查询指标配置→替换PromQL变量→区间查询Prometheus→替换指标名/标签名→拼接VictoriaMetrics JSON行格式→推送到 /insert/0/prometheus/api/v1/import。需传入 region、metricName、start、end、step，可选 variables")
    @PostMapping("/pushMetric")
    public Response<Boolean> pushMetric(@RequestBody PushMetricRequestVO request) {
        // 参数校验
        if (StringUtils.isBlank(request.getRegion())) {
            return Response.fail("region不能为空");
        }
        if (StringUtils.isBlank(request.getMetricName())) {
            return Response.fail("metricName不能为空");
        }
        if (StringUtils.isBlank(request.getStart())) {
            return Response.fail("start不能为空");
        }
        if (StringUtils.isBlank(request.getEnd())) {
            return Response.fail("end不能为空");
        }
        if (StringUtils.isBlank(request.getStep())) {
            return Response.fail("step不能为空");
        }

        boolean success = prometheusService.pushMetricToVictoriaMetrics(
                request.getMetricName(), request.getRegion(),
                request.getStart(), request.getEnd(), request.getStep(),
                request.getVariables());
        return success ? Response.success(true) : Response.fail("推送失败");
    }

    /**
     * 批量推送所有启用指标到VictoriaMetrics
     * <p>
     * 遍历 prom_metric_lib 表中所有 status=1 的指标配置，
     * 逐一执行 查询→替换指标名/标签名→拼接JSON→推送 流程。
     * <p>
     * 返回每个指标的推送状态，便于排查失败指标。
     * @return 每个指标的推送结果列表
     */
    @Operation(summary = "批量推送全指标到VictoriaMetrics", description = "遍历 prom_metric_lib 表中所有 status=1 的指标配置，逐一执行 查询→替换指标名/标签名→拼接JSON→推送。返回每个指标的推送状态列表。需传入 start、end、step，可选 variables")
    @PostMapping("/pushAllMetrics")
    public Response<List<Map<String, Object>>> pushAllMetrics(@RequestBody PushMetricRequestVO request) {
        // 参数校验
        if (StringUtils.isBlank(request.getStart())) {
            return Response.fail("start不能为空");
        }
        if (StringUtils.isBlank(request.getEnd())) {
            return Response.fail("end不能为空");
        }
        if (StringUtils.isBlank(request.getStep())) {
            return Response.fail("step不能为空");
        }

        List<Map<String, Object>> results = prometheusService.pushAllMetricsToVictoriaMetrics(request.getStart(), request.getEnd(), request.getStep(), request.getVariables());
        return Response.success(results);
    }

    /**
     * 多指标省份聚合查询
     * <p>
     * 根据用户传入的多个指标名和区域编码，从 prom_metric_lib 表匹配每个指标的 PromQL 配置，
     * 多线程并发查询 VictoriaMetrics，将各指标结果按省份（province 标签）分组聚合返回。
     * <p>
     * 省份名称通过 prom_region 表解析，确保返回的是可读的中文名称。
     * <p>
     * 单个指标查询失败不影响其他指标，无省份标签的结果行会被跳过。
     *
     * @param request 请求参数，包含 metricNames（必填）、region（必填）、time（可选）
     * @return 按省份分组的指标数据列表，每个省份对象包含 provinceCode、provinceName、metrics 列表
     */
    @Operation(summary = "多指标省份聚合查询", description = "根据多个指标名和区域编码，多线程并发查询VictoriaMetrics，将各指标结果按省份（province标签）分组聚合返回。省份名称通过 prom_region 表解析为中文名称。需传入 metricNames、region，可选 time")
    @PostMapping("/provinceMetrics")
    public Response<List<ProvinceMetricResultVO>> provinceMetrics(
            @RequestBody ProvinceRangeMetricsRequestVO request) {
        // 参数校验
        if (request.getMetricNames() == null || request.getMetricNames().isEmpty()) {
            return Response.fail("metricNames不能为空");
        }
        if (StringUtils.isBlank(request.getRegion())) {
            return Response.fail("region不能为空");
        }
        if (StringUtils.isBlank(request.getDataSourceCode())) {
            request.setDataSourceCode(".*");
        }
        if (StringUtils.isBlank(request.getRangeType())) {
            return Response.fail("rangeType不能为空");
        }


        // 1. 获取基础入参
        String rangeType = request.getRangeType();
        long nowSec = System.currentTimeMillis() / 1000;
        long currStartSec;  // 当前窗口起始时间戳
        long currEndSec = nowSec; // 当前窗口结束=当前时间
        long currWindowDay;      // 当前窗口总天数

        switch (rangeType) {
            case "7d":
                currWindowDay = 7;
                currStartSec = nowSec - currWindowDay * SEC_PER_DAY;
                break;
            case "1m":
                currWindowDay = 30;
                currStartSec = nowSec - currWindowDay * SEC_PER_DAY;
                break;
            case "6m":
                currWindowDay = 180;
                currStartSec = nowSec - currWindowDay * SEC_PER_DAY;
                break;
            case "custom":
                // 自定义时间段参数校验
                String startStr = request.getStart();
                String endStr = request.getEnd();
                if (StringUtils.isBlank(startStr) || StringUtils.isBlank(endStr)) {
                    return Response.fail("自定义时间范围时 start 和 end 不能为空");
                }
                long customStart;
                long customEnd;
                try {
                    customStart = Long.parseLong(startStr);
                    customEnd = Long.parseLong(endStr);
                } catch (NumberFormatException e) {
                    return Response.fail("自定义时间戳必须为数字");
                }
                // 时间合法性校验
                if (customEnd <= customStart || customStart < 0) {
                    return Response.fail("结束时间不能早于等于开始时间，时间戳不能为负数");
                }
                currStartSec = customStart;
                currEndSec = customEnd;
                // 计算自定义窗口总天数（向上取整）
                long windowSec = customEnd - customStart;
                currWindowDay = (windowSec + SEC_PER_DAY - 1) / SEC_PER_DAY;
                break;
            default:
                return Response.fail("不支持的 rangeType: " + rangeType + "，支持 7d/1m/6m/custom");
        }

        // ===================== 核心优化：环比偏移 = 当前窗口自身时长 =====================
        // 偏移总秒数 = 当前窗口天数 * 一天秒数
        long compareOffsetSec = currWindowDay * SEC_PER_DAY;
        // 上期窗口整体向前偏移一个完整窗口
        long preStartSec = currStartSec - compareOffsetSec;
        long preEndSec = currEndSec - compareOffsetSec;

        // 2. 模板天单位参数
        String range = currWindowDay + "d";
        // rangeStart：子查询读取天数 = 当前窗口 + 一个偏移窗口时长
        String rangeStart =  currWindowDay + "d";
        // rangeEnd：环比偏移基准天数 = 当前窗口天数
        String rangeEnd = (currWindowDay + currWindowDay) + "d";
        // 4. 时间戳字符串参数（供PromQL time()过滤使用）
        String currTsStart = String.valueOf(currStartSec);
        String currTsEnd = String.valueOf(currEndSec);
        String preTsStart = String.valueOf(preStartSec);
        String preTsEnd = String.valueOf(preEndSec);

        List<ProvinceMetricResultVO> result = prometheusService.queryMetricsByProvinceGrouped(
                request.getMetricNames(), request.getRegion(), request.getDataSourceCode(),
                String.valueOf(nowSec), range, rangeStart, rangeEnd);
        return Response.success(result);
    }

    /**
     * 多指标省份区间查询
     * <p>
     * 与 provinceRangeMetrics 类似，但使用区间查询（range query）获取一段时间内的采样序列。
     * 支持预设时间范围（近7天/近1月/近半年）和自定义时间范围。
     * <p>
     * 返回每个省份下各指标的完整时间序列数据（values + timestamps 数组）。
     *
     * @param request 请求参数，包含 metricNames、region、rangeType、step，自定义时需传 start/end
     * @return 按省份分组的区间指标数据列表
     */
    @Operation(summary = "多指标省份区间查询", description = "与 provinceMetrics 类似但使用区间查询，获取一段时间内的采样序列。支持预设时间范围（7d/1m/6m）和自定义时间范围（custom）。需传入 metricNames、region、rangeType、step，custom时还需 start、end")
    @PostMapping("/provinceRangeMetrics")
    public Response<List<ProvinceRangeMetricsResultVO>> provinceRangeMetrics(
            @RequestBody ProvinceRangeMetricsRequestVO request) {
        // 参数校验
        if (request.getMetricNames() == null || request.getMetricNames().isEmpty()) {
            return Response.fail("metricNames不能为空");
        }
        if (StringUtils.isBlank(request.getRegion())) {
            return Response.fail("region不能为空");
        }
        if (StringUtils.isBlank(request.getRangeType())) {
            return Response.fail("rangeType不能为空");
        }
        if (StringUtils.isBlank(request.getStep())) {
            return Response.fail("step不能为空");
        }
        if (StringUtils.isBlank(request.getDataSourceCode())) {
            request.setDataSourceCode(".*");
        }

        // 计算时间范围
        String start;
        String end;
        long now = System.currentTimeMillis() / 1000;

        switch (request.getRangeType()) {
            case "7d":
                start = String.valueOf(now - 7 * 24 * 3600);
                end = String.valueOf(now);
                break;
            case "1m":
                start = String.valueOf(now - 30 * 24 * 3600);
                end = String.valueOf(now);
                break;
            case "6m":
                start = String.valueOf(now - 180 * 24 * 3600);
                end = String.valueOf(now);
                break;
            case "custom":
                if (StringUtils.isBlank(request.getStart()) || StringUtils.isBlank(request.getEnd())) {
                    return Response.fail("自定义时间范围时 start 和 end 不能为空");
                }
                start = request.getStart();
                end = request.getEnd();
                break;
            default:
                return Response.fail("不支持的 rangeType: " + request.getRangeType() + "，支持 7d/1m/6m/custom");
        }

        // 1. 获取基础入参
        String rangeType = request.getRangeType();
        long nowSec = System.currentTimeMillis() / 1000;
        long currStartSec;  // 当前窗口起始时间戳
        long currEndSec = nowSec; // 当前窗口结束=当前时间
        long currWindowDay;      // 当前窗口总天数

        switch (rangeType) {
            case "7d":
                currWindowDay = 7;
                currStartSec = nowSec - currWindowDay * SEC_PER_DAY;
                break;
            case "1m":
                currWindowDay = 30;
                currStartSec = nowSec - currWindowDay * SEC_PER_DAY;
                break;
            case "6m":
                currWindowDay = 180;
                currStartSec = nowSec - currWindowDay * SEC_PER_DAY;
                break;
            case "custom":
                // 自定义时间段参数校验
                String startStr = request.getStart();
                String endStr = request.getEnd();
                if (StringUtils.isBlank(startStr) || StringUtils.isBlank(endStr)) {
                    return Response.fail("自定义时间范围时 start 和 end 不能为空");
                }
                long customStart;
                long customEnd;
                try {
                    customStart = Long.parseLong(startStr);
                    customEnd = Long.parseLong(endStr);
                } catch (NumberFormatException e) {
                    return Response.fail("自定义时间戳必须为数字");
                }
                // 时间合法性校验
                if (customEnd <= customStart || customStart < 0) {
                    return Response.fail("结束时间不能早于等于开始时间，时间戳不能为负数");
                }
                currStartSec = customStart;
                currEndSec = customEnd;
                // 计算自定义窗口总天数（向上取整）
                long windowSec = customEnd - customStart;
                currWindowDay = (windowSec + SEC_PER_DAY - 1) / SEC_PER_DAY;
                break;
            default:
                return Response.fail("不支持的 rangeType: " + rangeType + "，支持 7d/1m/6m/custom");
        }

        // ===================== 核心优化：环比偏移 = 当前窗口自身时长 =====================
        // 偏移总秒数 = 当前窗口天数 * 一天秒数
        long compareOffsetSec = currWindowDay * SEC_PER_DAY;
        // 上期窗口整体向前偏移一个完整窗口
        long preStartSec = currStartSec - compareOffsetSec;
        long preEndSec = currEndSec - compareOffsetSec;

        // 2. 模板天单位参数
        String range = currWindowDay + "d";
        // rangeStart：子查询读取天数 = 当前窗口 + 一个偏移窗口时长
        String rangeStart =  currWindowDay + "d";
        // rangeEnd：环比偏移基准天数 = 当前窗口天数
        String rangeEnd = (currWindowDay + currWindowDay) + "d";
        List<ProvinceRangeMetricsResultVO> result = prometheusService.queryRangeMetricsByProvinceGrouped(
                request.getMetricNames(), request.getRegion(), range, rangeStart, rangeEnd, start, end, request.getStep(), request.getDataSourceCode());
        return Response.success(result);
    }


    /**
     * 多指标省份区间查询
     * <p>
     * 与 /queryModelInvocationDetails 类似，但使用区间查询（range query）获取一段时间内的采样序列。
     * 支持预设时间范围（近7天/近1月/近半年）和自定义时间范围。
     * <p>
     * 返回每个省份下各指标的完整时间序列数据（values + timestamps 数组）。
     *
     * @param request 请求参数，包含 metricNames、region、rangeType、step，自定义时需传 start/end
     * @return 按省份分组的区间指标数据列表
     */
    @Operation(summary = "查询模型调用明细", description = "")
    @PostMapping("/queryModelInvocationDetails")
    public Response<List<ModelInvocationDetailsVo>> queryModelInvocationDetails(@RequestBody ProvinceRangeMetricsRequestVO request){
        // 参数校验
        if (request.getMetricNames() == null || request.getMetricNames().isEmpty()) {
            return Response.fail("metricNames不能为空");
        }
        if (StringUtils.isBlank(request.getRegion())) {
            return Response.fail("region不能为空");
        }
        if (StringUtils.isBlank(request.getRangeType())) {
            return Response.fail("rangeType不能为空");
        }
        // 计算时间范围
        String start;
        String end;
        long now = System.currentTimeMillis() / 1000;

        switch (request.getRangeType()) {
            case "7d":
                start = String.valueOf(now - 7 * 24 * 3600);
                end = String.valueOf(now);
                break;
            case "1m":
                start = String.valueOf(now - 30 * 24 * 3600);
                end = String.valueOf(now);
                break;
            case "6m":
                start = String.valueOf(now - 180 * 24 * 3600);
                end = String.valueOf(now);
                break;
            case "custom":
                if (StringUtils.isBlank(request.getStart()) || StringUtils.isBlank(request.getEnd())) {
                    return Response.fail("自定义时间范围时 start 和 end 不能为空");
                }
                start = request.getStart();
                end = request.getEnd();
                break;
            default:
                return Response.fail("不支持的 rangeType: " + request.getRangeType() + "，支持 7d/1m/6m/custom");
        }

        List<ModelInvocationDetailsVo> result = prometheusService.queryModelInvocationDetails(
                request.getMetricNames(), request.getRegion(), start, end,"60");
        return Response.success(result);
    }

    @PostMapping("/getPromMetricLibByName")
    public Response<PromMetricLib> getPromMetricLibByName(@RequestBody Map<String,String> request){
        if (null  == request && !request.containsKey("metricChnName")) {
            return Response.fail("参数异常 要喊 metricChnName");
        }
        if(!StringUtils.isNotBlank(request.get("metricChnName"))){
            return Response.fail("请输入 metricChnName信息");
        }

        String metricChnName = request.get("metricChnName");
        return Response.success(prometheusService.getPromMetricLib(metricChnName));
    }

    @Operation(summary = "计算能力使用趋势", description = "")
    @PostMapping("/getTrendOfComputingPowerUsage")
    public Response<List<ProvinceRangeMetricsResultVO>> getTrendOfComputingPowerUsage(
            @RequestBody ProvinceRangeMetricsRequestVO request) {
        // 参数校验
        if (request.getMetricNames() == null || request.getMetricNames().isEmpty()) {
            return Response.fail("metricNames不能为空");
        }
        if (StringUtils.isBlank(request.getRegion())) {
            return Response.fail("region不能为空");
        }
        if (StringUtils.isBlank(request.getRangeType())) {
            return Response.fail("rangeType不能为空");
        }
        if (StringUtils.isBlank(request.getStep())) {
            return Response.fail("step不能为空");
        }
        if (StringUtils.isBlank(request.getDataSourceCode())) {
            request.setDataSourceCode(".*");
        }

        // 计算时间范围
        String start;
        String end;
        long now = System.currentTimeMillis() / 1000;

        switch (request.getRangeType()) {
            case "7d":
                start = String.valueOf(now - 7 * 24 * 3600);
                end = String.valueOf(now);
                break;
            case "1m":
                start = String.valueOf(now - 30 * 24 * 3600);
                end = String.valueOf(now);
                break;
            case "6m":
                start = String.valueOf(now - 180 * 24 * 3600);
                end = String.valueOf(now);
                break;
            case "custom":
                if (StringUtils.isBlank(request.getStart()) || StringUtils.isBlank(request.getEnd())) {
                    return Response.fail("自定义时间范围时 start 和 end 不能为空");
                }
                start = request.getStart();
                end = request.getEnd();
                break;
            default:
                return Response.fail("不支持的 rangeType: " + request.getRangeType() + "，支持 7d/1m/6m/custom");
        }

        // 1. 获取基础入参
        String rangeType = request.getRangeType();
        long nowSec = System.currentTimeMillis() / 1000;
        long currStartSec;  // 当前窗口起始时间戳
        long currEndSec = nowSec; // 当前窗口结束=当前时间
        long currWindowDay;      // 当前窗口总天数

        switch (rangeType) {
            case "7d":
                currWindowDay = 7;
                currStartSec = nowSec - currWindowDay * SEC_PER_DAY;
                break;
            case "1m":
                currWindowDay = 30;
                currStartSec = nowSec - currWindowDay * SEC_PER_DAY;
                break;
            case "6m":
                currWindowDay = 180;
                currStartSec = nowSec - currWindowDay * SEC_PER_DAY;
                break;
            case "custom":
                // 自定义时间段参数校验
                String startStr = request.getStart();
                String endStr = request.getEnd();
                if (StringUtils.isBlank(startStr) || StringUtils.isBlank(endStr)) {
                    return Response.fail("自定义时间范围时 start 和 end 不能为空");
                }
                long customStart;
                long customEnd;
                try {
                    customStart = Long.parseLong(startStr);
                    customEnd = Long.parseLong(endStr);
                } catch (NumberFormatException e) {
                    return Response.fail("自定义时间戳必须为数字");
                }
                // 时间合法性校验
                if (customEnd <= customStart || customStart < 0) {
                    return Response.fail("结束时间不能早于等于开始时间，时间戳不能为负数");
                }
                currStartSec = customStart;
                currEndSec = customEnd;
                // 计算自定义窗口总天数（向上取整）
                long windowSec = customEnd - customStart;
                currWindowDay = (windowSec + SEC_PER_DAY - 1) / SEC_PER_DAY;
                break;
            default:
                return Response.fail("不支持的 rangeType: " + rangeType + "，支持 7d/1m/6m/custom");
        }

        // ===================== 核心优化：环比偏移 = 当前窗口自身时长 =====================
        // 偏移总秒数 = 当前窗口天数 * 一天秒数
        long compareOffsetSec = currWindowDay * SEC_PER_DAY;
        // 上期窗口整体向前偏移一个完整窗口
        long preStartSec = currStartSec - compareOffsetSec;
        long preEndSec = currEndSec - compareOffsetSec;

        // 2. 模板天单位参数
        String range = currWindowDay + "d";
        // rangeStart：子查询读取天数 = 当前窗口 + 一个偏移窗口时长
        String rangeStart =  currWindowDay + "d";
        // rangeEnd：环比偏移基准天数 = 当前窗口天数
        String rangeEnd = (currWindowDay + currWindowDay) + "d";
        List<ProvinceRangeMetricsResultVO> result = prometheusService.queryRangeMetricsByProvinceGrouped(
                request.getMetricNames(), request.getRegion(), range, rangeStart, rangeEnd, start, end, request.getStep(), request.getDataSourceCode());
        return Response.success(result);

    }
}
