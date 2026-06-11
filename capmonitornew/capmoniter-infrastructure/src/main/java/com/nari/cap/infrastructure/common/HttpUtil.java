package com.nari.cap.infrastructure.common;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * HTTP公共工具类
 * <p>
 * 从 {@link com.nari.cap.infrastructure.adapter.repository.PrometheusRepository} 中抽取的通用HTTP请求方法，
 * 供 PrometheusRepository（查询Prometheus）和 VictoriaMetricsRepository（推送数据到VictoriaMetrics） 共同复用。
 * <p>
 * 提供三种核心能力：
 * <ul>
 *   <li>{@link #executeRequest} - 通用HTTP请求，支持GET/POST，返回JSONObject（用于Prometheus查询）</li>
 *   <li>{@link #doPostForm} - 表单POST快捷方法（用于Prometheus /api/v1/query 等接口）</li>
 *   <li>{@link #postJson} - JSON格式POST，返回成功/失败布尔值（用于VictoriaMetrics /api/v1/import 推送）</li>
 * </ul>
 *
 * @see com.nari.cap.infrastructure.adapter.repository.PrometheusRepository
 * @see com.nari.cap.infrastructure.adapter.repository.VictoriaMetricsRepository
 */
@Slf4j
public class HttpUtil {

    /** 默认连接超时时间（毫秒） */
    private static final int DEFAULT_CONNECT_TIMEOUT = 5000;

    /** 默认读取超时时间（毫秒） */
    private static final int DEFAULT_READ_TIMEOUT = 10000;

    /**
     * 执行HTTP请求，返回JSONObject响应
     * <p>
     * 通用HTTP请求方法，支持GET和POST。POST时会将requestBody写入输出流。
     * 请求成功后，将响应体解析为JSONObject返回。
     * <p>
     * 使用场景：查询Prometheus的 /api/v1/query 和 /api/v1/query_range 接口
     *
     * @param method      请求方法，支持 "GET" 或 "POST"
     * @param requestUrl  完整的请求URL（含协议、主机、端口、路径、查询参数）
     * @param requestBody 请求体内容，POST时使用；GET时可传null
     * @param contentType Content-Type请求头，如 "application/x-www-form-urlencoded; charset=UTF-8"
     * @return 服务端返回的JSON响应体，解析为JSONObject
     * @throws RuntimeException 当HTTP状态码非2xx或请求发生异常时抛出
     */
    public static JSONObject executeRequest(String method, String requestUrl, String requestBody, String contentType) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(requestUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(DEFAULT_CONNECT_TIMEOUT);
            connection.setReadTimeout(DEFAULT_READ_TIMEOUT);
            connection.setRequestProperty("Accept", "application/json");
            if ("POST".equals(method)) {
                byte[] bodyBytes = requestBody == null ? new byte[0] : requestBody.getBytes(StandardCharsets.UTF_8);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", contentType);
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
                throw new RuntimeException("HTTP request failed, status=" + responseCode + ", body=" + body);
            }

            return JSON.parseObject(body.toString());
        } catch (Exception e) {
            log.error("HTTP request failed, url={}", requestUrl, e);
            throw new RuntimeException("HTTP request failed", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * 执行POST请求（application/x-www-form-urlencoded格式），返回JSONObject响应
     * <p>
     * 封装 {@link #executeRequest}，固定使用POST方法和表单Content-Type。
     * 适用于Prometheus的查询接口，其请求参数以form形式提交。
     *
     * @param requestUrl 完整的请求URL
     * @param requestBody 表单格式的请求体，如 "query=up&time=1234567890"
     * @return 服务端返回的JSON响应体，解析为JSONObject
     */
    public static JSONObject doPostForm(String requestUrl, String requestBody) {
        return executeRequest("POST", requestUrl, requestBody, "application/x-www-form-urlencoded; charset=UTF-8");
    }

    /**
     * 执行POST请求，推送JSON数据到指定URL（不带认证）
     * <p>
     * 详见 {@link #postJson(String, String, String, String)}
     *
     * @param requestUrl 目标URL
     * @param jsonBody   JSON格式的请求体
     * @return true-推送成功，false-推送失败
     */
    public static boolean postJson(String requestUrl, String jsonBody) {
        return postJson(requestUrl, jsonBody, null, null);
    }

    /**
     * 执行POST请求，推送JSON数据到指定URL（支持Basic Auth认证）
     * <p>
     * 与无认证版本不同，此方法：
     * <ul>
     *   <li>当username和password非空时，添加HTTP Basic Authentication请求头</li>
     *   <li>Authorization头格式：Basic base64(username:password)</li>
     * </ul>
     * <p>
     * 使用场景：推送数据到需要认证的VictoriaMetrics集群端点
     *
     * @param requestUrl 目标URL，如 http://10.149.157.101:8427/api/v1/import
     * @param jsonBody   JSON格式的请求体
     * @param username   Basic Auth用户名（可为null，表示不认证）
     * @param password   Basic Auth密码（可为null，表示不认证）
     * @return true-推送成功（HTTP 2xx），false-推送失败
     */
    public static boolean postJson(String requestUrl, String jsonBody, String username, String password) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(requestUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(DEFAULT_CONNECT_TIMEOUT);
            connection.setReadTimeout(DEFAULT_READ_TIMEOUT);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            // 设置Basic Auth认证头（用户名和密码非空时生效）
            if (username != null && !username.trim().isEmpty()
                    && password != null && !password.trim().isEmpty()) {
                String credentials = username + ":" + password;
                String encodedAuth = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
                connection.setRequestProperty("Authorization", "Basic " + encodedAuth);
            }

            byte[] bodyBytes = jsonBody == null ? new byte[0] : jsonBody.getBytes(StandardCharsets.UTF_8);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Length", String.valueOf(bodyBytes.length));
            OutputStream outputStream = connection.getOutputStream();
            outputStream.write(bodyBytes);
            outputStream.flush();
            outputStream.close();

            int responseCode = connection.getResponseCode();
            if (responseCode >= 200 && responseCode < 300) {
                return true;
            }
            // 读取错误响应
            StringBuilder errorBody = new StringBuilder();
            InputStream errorStream = connection.getErrorStream();
            if (errorStream != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(errorStream, StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    errorBody.append(line);
                }
                reader.close();
            }
            log.error("POST JSON failed, status={}, body={}", responseCode, errorBody);
            return false;
        } catch (Exception e) {
            log.error("POST JSON failed, url={}", requestUrl, e);
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * 构建请求URL
     * <p>
     * 将baseUrl、apiPath、queryString拼接成完整URL。
     * 自动处理baseUrl末尾的斜杠，避免出现双斜杠。
     * <p>
     * 示例：
     * <pre>
     * buildRequestUrl("http://localhost:9090", "/api/v1/query", "query=up") → "http://localhost:9090/api/v1/query?query=up"
     * buildRequestUrl("http://localhost:9090/", "/api/v1/import", null)     → "http://localhost:9090/api/v1/import"
     * </pre>
     *
     * @param baseUrl     基础URL，如 http://localhost:9090，末尾有无斜杠均可
     * @param apiPath     API路径，如 /api/v1/query
     * @param queryString 查询参数字符串（可为null或空），如 "query=up&time=123"
     * @return 拼接后的完整URL
     */
    public static String buildRequestUrl(String baseUrl, String apiPath, String queryString) {
        String base = baseUrl == null ? "" : baseUrl.trim();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        String path = apiPath;
        if (queryString == null || queryString.trim().isEmpty()) {
            return base + path;
        }
        return base + path + "?" + queryString;
    }
}
