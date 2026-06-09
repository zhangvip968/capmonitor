package com.nari.cap.infrastructure.adapter.repository;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.nari.cap.domain.prometheus.adapter.repository.IPrometheusRepository;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusRangeQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Repository
public class PrometheusRepository  implements IPrometheusRepository {

    private static final String QUERY_API = "/api/v1/query";
    private static final String QUERY_RANGE_API = "/api/v1/query_range";

    @Value("${prometheus.base-url}")
    private String prometheusBaseUrl;

    @Value("${victoria-metrics.base-url:}")
    private String victoriaMetricsBaseUrl;

    @Override
    public PrometheusResultVO query(PrometheusQueryVO queryVO) {
        return doInstantQuery(prometheusBaseUrl, queryVO);
    }

    @Override
    public PrometheusResultVO queryRange(PrometheusRangeQueryVO rangeQueryVO) {
        return doRangeQuery(prometheusBaseUrl, rangeQueryVO);
    }

    @Override
    public PrometheusResultVO queryVictoriaMetrics(PrometheusQueryVO queryVO) {
        return doInstantQuery(resolveVictoriaMetricsBaseUrl(), queryVO);
    }

    @Override
    public PrometheusResultVO queryRangeVictoriaMetrics(PrometheusRangeQueryVO rangeQueryVO) {
        return doRangeQuery(resolveVictoriaMetricsBaseUrl(), rangeQueryVO);
    }

    private PrometheusResultVO doInstantQuery(String baseUrl, PrometheusQueryVO queryVO) {
        StringBuilder queryString = new StringBuilder("query=").append(urlEncode(queryVO.getQuery()));
        if (queryVO.getTime() != null && !queryVO.getTime().trim().isEmpty()) {
            queryString.append("&time=").append(urlEncode(queryVO.getTime()));
        }
        JSONObject response = doPost(baseUrl, QUERY_API, queryString.toString());
        return buildPrometheusResult(response);
    }

    private PrometheusResultVO doRangeQuery(String baseUrl, PrometheusRangeQueryVO rangeQueryVO) {
        String queryString = "query=" + urlEncode(rangeQueryVO.getQuery())
                + "&start=" + urlEncode(rangeQueryVO.getStart())
                + "&end=" + urlEncode(rangeQueryVO.getEnd())
                + "&step=" + urlEncode(rangeQueryVO.getStep());
        JSONObject response = doPost(baseUrl, QUERY_RANGE_API, queryString);
        return buildPrometheusResult(response);
    }

    private JSONObject doPost(String baseUrl, String apiPath, String requestBody) {
        String requestUrl = buildRequestUrl(baseUrl, apiPath, null);
        return executeRequest("POST", requestUrl, requestBody);
    }

    private JSONObject executeRequest(String method, String requestUrl, String requestBody) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(requestUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("Accept", "application/json");
            if ("POST".equals(method)) {
                byte[] bodyBytes = requestBody == null ? new byte[0] : requestBody.getBytes(StandardCharsets.UTF_8);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                connection.setRequestProperty("Content-Length", String.valueOf(bodyBytes.length));
                OutputStream outputStream = connection.getOutputStream();
                outputStream.write(bodyBytes);
                outputStream.flush();
                outputStream.close();
            }

            int responseCode = connection.getResponseCode();
            StringBuilder body = new StringBuilder();
            InputStream stream = responseCode >= 200 && responseCode < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();
            if (stream != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
                reader.close();
            }

            if (responseCode < 200 || responseCode >= 300) {
                throw new RuntimeException("Metrics query failed, status=" + responseCode + ", body=" + body);
            }

            JSONObject response = JSON.parseObject(body.toString());
            if (!"success".equalsIgnoreCase(response.getString("status"))) {
                throw new RuntimeException("Metrics query failed, response=" + body);
            }
            return response;
        } catch (Exception e) {
            log.error("Query metrics failed, url={}", requestUrl, e);
            throw new RuntimeException("Query metrics failed", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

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

    private String buildRequestUrl(String baseUrl, String apiPath, String queryString) {
        baseUrl = normalizeBaseUrl(baseUrl);
        if (baseUrl.isEmpty()) {
            throw new IllegalStateException("Metrics base-url is not configured");
        }
        if (apiPath == null) {
            apiPath = "";
        }
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        if (queryString == null || queryString.trim().isEmpty()) {
            return baseUrl + apiPath;
        }
        return baseUrl + apiPath + "?" + queryString;
    }

    private String resolveVictoriaMetricsBaseUrl() {
        String baseUrl = normalizeBaseUrl(victoriaMetricsBaseUrl);
        if (!baseUrl.isEmpty()) {
            return baseUrl;
        }
        return normalizeBaseUrl(prometheusBaseUrl);
    }

    private String normalizeBaseUrl(String baseUrl) {
        return baseUrl == null ? "" : baseUrl.trim();
    }

    private String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new RuntimeException("URL encode failed", e);
        }
    }
}
