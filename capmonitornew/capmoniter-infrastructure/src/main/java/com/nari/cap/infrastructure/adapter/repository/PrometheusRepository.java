package com.nari.cap.infrastructure.adapter.repository;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.nari.cap.domain.prometheus.adapter.repository.IPrometheusRepository;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusRangeQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;
import com.nari.cap.types.common.HttpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Prometheus查询仓储实现
 * <p>
 * 实现 {@link com.nari.cap.domain.prometheus.adapter.repository.IPrometheusRepository} 接口，
 * 通过HTTP POST查询Prometheus的即时查询和区间查询接口。
 * <p>
 * HTTP请求逻辑委托给 {@link com.nari.cap.types.common.HttpUtil} 工具类，
 * 本类只负责参数组装、URL编码、响应验证和结果构建。
 * <p>
 * 同时支持通过VictoriaMetrics的PromQL兼容接口查询数据（VM支持Prometheus查询API）。
 *
 * @see com.nari.cap.types.common.HttpUtil
 * @see com.nari.cap.domain.prometheus.adapter.repository.IPrometheusRepository
 */
@Slf4j
@Repository
public class PrometheusRepository implements IPrometheusRepository {

    /** Prometheus即时查询API路径 */
    private static final String QUERY_API = "/api/v1/query";

    /** Prometheus区间查询API路径 */
    private static final String QUERY_RANGE_API = "/api/v1/query_range";

    /** Prometheus服务基础URL，通过配置项 prometheus.base-url 设置 */
    @Value("${prometheus.base-url}")
    private String prometheusBaseUrl;

    /** VictoriaMetrics服务基础URL，通过配置项 victoria-metrics.base-url 设置，为空时回退到prometheusBaseUrl */
    @Value("${victoria-metrics.base-url:}")
    private String victoriaMetricsBaseUrl;

    private static final String METRICS_QUERY_API = "/select/0/prometheus/api/v1/query";
    private static final String METRICS_RANGE_API = "/select/0/prometheus/api/v1/query_range";

    /** VictoriaMetrics查询认证用户名，集群模式下作为租户ID路由，为空则不发送认证头 */
    @Value("${victoria-metrics.username:}")
    private String victoriaMetricsUsername;

    /** VictoriaMetrics查询认证密码 */
    @Value("${victoria-metrics.password:}")
    private String victoriaMetricsPassword;

    /**
     * 查询Prometheus即时数据
     * <p>
     * 通过Prometheus的 /api/v1/query 接口执行即时查询。
     *
     * @param queryVO 查询参数，包含PromQL语句和可选的时间戳
     * @return 查询结果，包含状态、结果类型和时序数据列表
     */
    @Override
    public PrometheusResultVO query(PrometheusQueryVO queryVO) {
        return doInstantQuery(prometheusBaseUrl, QUERY_API, queryVO, null, false);
    }

    /**
     * 查询Prometheus区间数据
     * <p>
     * 通过Prometheus的 /api/v1/query_range 接口执行区间查询。
     *
     * @param rangeQueryVO 区间查询参数，包含PromQL语句、起止时间和步长
     * @return 查询结果，包含状态、结果类型和时序数据列表
     */
    @Override
    public PrometheusResultVO queryRange(PrometheusRangeQueryVO rangeQueryVO) {
        return doRangeQuery(prometheusBaseUrl, QUERY_RANGE_API, rangeQueryVO, null, false);
    }

    /**
     * 通过VictoriaMetrics查询即时数据
     * <p>
     * 利用VictoriaMetrics兼容Prometheus查询API的特性，
     * 通过VM的 /api/v1/query 接口查询数据。
     *
     * @param queryVO 查询参数
     * @return 查询结果
     */
    @Override
    public PrometheusResultVO queryVictoriaMetrics(PrometheusQueryVO queryVO) {
        return doInstantQuery(resolveVictoriaMetricsBaseUrl(), METRICS_QUERY_API, queryVO,
                resolveAuth(victoriaMetricsUsername, victoriaMetricsPassword), true);
    }

    /**
     * 通过VictoriaMetrics查询区间数据
     * <p>
     * 利用VictoriaMetrics兼容Prometheus查询API的特性，
     * 通过VM的 /api/v1/query_range 接口查询数据。
     *
     * @param rangeQueryVO 区间查询参数
     * @return 查询结果
     */
    @Override
    public PrometheusResultVO queryRangeVictoriaMetrics(PrometheusRangeQueryVO rangeQueryVO) {
        return doRangeQuery(resolveVictoriaMetricsBaseUrl(), METRICS_RANGE_API, rangeQueryVO,
                resolveAuth(victoriaMetricsUsername, victoriaMetricsPassword), true);
    }

    /**
     * 执行即时查询
     * <p>
     * 组装查询参数（query + 可选的time），调用 {@link HttpUtil#doPostForm} 发送请求，
     * 然后构建 {@link PrometheusResultVO} 返回。
     *
     * @param baseUrl Prometheus或VictoriaMetrics的基础URL
     * @param queryVO 查询参数
     * @param auth    Basic Auth认证信息数组 [username, password]，为null则不发送认证头
     * @return 查询结果
     */
    private PrometheusResultVO doInstantQuery(String baseUrl, String queryApi, PrometheusQueryVO queryVO, String[] auth, boolean isVictoriaMetrics) {
        // 组装查询参数：query是必需的，time是可选的
        StringBuilder queryString = new StringBuilder("query=").append(urlEncode(queryVO.getQuery()));
        if (queryVO.getTime() != null && !queryVO.getTime().trim().isEmpty()) {
            queryString.append("&time=").append(urlEncode(queryVO.getTime()));
        }
        if (queryVO.getStep() != null && !queryVO.getStep().trim().isEmpty()) {
            queryString.append("&step=").append(urlEncode(queryVO.getStep()));
        }
        // 使用HttpUtil发送表单POST请求（带认证或无认证）
        String requestUrl = HttpUtil.buildRequestUrl(baseUrl, queryApi, isVictoriaMetrics ? null : queryString.toString());
        String body = !isVictoriaMetrics ? null : queryString.toString();
        log.info("VM instant query request, url={}, body={}, hasAuth={}", requestUrl, body, auth != null);
        JSONObject response = auth != null
                ? HttpUtil.doPostForm(requestUrl, body, auth[0], auth[1])
                : HttpUtil.doPostForm(requestUrl, body);
        log.info("VM instant query raw response, query={}, body={}", queryVO.getQuery(), response.toJSONString());
        // 验证Prometheus响应状态
        validateResponseStatus(response);
        return buildPrometheusResult(response);
    }

    /**
     * 执行区间查询
     * <p>
     * 组装查询参数（query + start + end + step），调用 {@link HttpUtil#doPostForm} 发送请求，
     * 然后构建 {@link PrometheusResultVO} 返回。
     *
     * @param baseUrl       Prometheus或VictoriaMetrics的基础URL
     * @param rangeQueryVO  区间查询参数
     * @param auth          Basic Auth认证信息数组 [username, password]，为null则不发送认证头
     * @return 查询结果
     */
    private PrometheusResultVO doRangeQuery(String baseUrl, String queryApi, PrometheusRangeQueryVO rangeQueryVO, String[] auth, boolean isVictoriaMetrics) {
        // 组装区间查询参数
        String queryString = "query=" + urlEncode(rangeQueryVO.getQuery())
                + "&start=" + urlEncode(rangeQueryVO.getStart())
                + "&end=" + urlEncode(rangeQueryVO.getEnd())
                + "&step=" + urlEncode(rangeQueryVO.getStep());
        // 使用HttpUtil发送表单POST请求（带认证或无认证）
        String requestUrl = HttpUtil.buildRequestUrl(baseUrl, queryApi, isVictoriaMetrics ? null : queryString.toString());
        JSONObject response = auth != null
                ? HttpUtil.doPostForm(requestUrl, !isVictoriaMetrics ? null : queryString.toString(), auth[0], auth[1])
                : HttpUtil.doPostForm(requestUrl, !isVictoriaMetrics ? null : queryString.toString());
        // 验证Prometheus响应状态
        validateResponseStatus(response);
        log.info("VM range query raw response, query={}, body={}", rangeQueryVO.getQuery(), response.toJSONString());
        return buildPrometheusResult(response);
    }

    /**
     * 验证Prometheus响应状态
     * <p>
     * Prometheus查询成功时返回 {"status":"success",...}，
     * 如果status不是success，抛出运行时异常。
     *
     * @param response Prometheus返回的JSON响应
     * @throws RuntimeException 当status不是success时
     */
    private void validateResponseStatus(JSONObject response) {
        if (!"success".equalsIgnoreCase(response.getString("status"))) {
            throw new RuntimeException("Prometheus query failed, response=" + response.toJSONString());
        }
    }

    /**
     * 构建Prometheus查询结果
     * <p>
     * 从Prometheus响应JSON中提取data.result数组，
     * 将每个结果项转换为Map（包含metric标签集、value/values采样值），
     * 封装为 {@link PrometheusResultVO} 返回。
     *
     * @param response Prometheus返回的JSON响应
     * @return 结构化的查询结果
     */
    private PrometheusResultVO buildPrometheusResult(JSONObject response) {
        JSONObject data = response.getJSONObject("data");
        JSONArray result = data == null ? new JSONArray() : data.getJSONArray("result");
        List<Map<String, Object>> results = new ArrayList<>();
        if (result != null) {
            for (int i = 0; i < result.size(); i++) {
                JSONObject item = result.getJSONObject(i);
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("metric", item.getJSONObject("metric"));
                row.put("value", item.get("value"));
                row.put("values", item.get("values"));
                results.add(row);
            }
        }
        return PrometheusResultVO.builder()
                .status(response.getString("status"))
                .resultType(data == null ? null : data.getString("resultType"))
                .result(results)
                .build();
    }

    /**
     * 解析VictoriaMetrics基础URL
     * <p>
     * 优先使用 victoria-metrics.base-url 配置，
     * 如果为空则回退到 prometheus.base-url。
     *
     * @return 可用的基础URL
     * @throws IllegalStateException 当两个URL都未配置时
     */
    private String resolveVictoriaMetricsBaseUrl() {
        String baseUrl = normalizeBaseUrl(victoriaMetricsBaseUrl);
        if (!baseUrl.isEmpty()) {
            return baseUrl;
        }
        return normalizeBaseUrl(prometheusBaseUrl);
    }

    /**
     * 规范化基础URL
     * <p>
     * 去除前后空白，null转为空字符串。
     *
     * @param baseUrl 原始URL
     * @return 规范化后的URL
     */
    private String normalizeBaseUrl(String baseUrl) {
        return baseUrl == null ? "" : baseUrl.trim();
    }

    /**
     * URL编码
     * <p>
     * 将字符串以UTF-8编码为application/x-www-form-urlencoded格式，
     * 用于组装Prometheus查询参数。
     *
     * @param value 待编码的字符串
     * @return 编码后的字符串
     * @throws RuntimeException 编码失败时抛出
     */
    private String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException("URL encode failed", e);
        }
    }

    /**
     * 解析认证信息
     * <p>
     * 当用户名和密码都不为空时返回 [username, password] 数组，
     * 否则返回null（表示不发送认证头）。
     *
     * @param username 用户名
     * @param password 密码
     * @return 认证信息数组，或null
     */
    private String[] resolveAuth(String username, String password) {
        if (username != null && !username.trim().isEmpty()
                && password != null && !password.trim().isEmpty()) {
            return new String[]{username.trim(), password.trim()};
        }
        return null;
    }
}
