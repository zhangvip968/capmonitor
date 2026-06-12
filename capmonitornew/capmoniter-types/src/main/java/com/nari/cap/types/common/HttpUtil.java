package com.nari.cap.types.common;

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
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * HTTP公共工具类
 * <p>
 * 通用HTTP请求工具，支持GET/POST、表单/JSON、二进制POST、Basic Auth、多格式响应返回。
 * 放置在 types 公共模块，供 domain 和 infrastructure 层共同复用。
 *
 * @see #postJson(String, String, String, String) JSON格式POST
 * @see #postBinary(String, byte[], String, Map, String, String, int) 二进制POST（支持Protobuf/Snappy）
 * @see #doGet(String) GET请求
 */
@Slf4j
public class HttpUtil {

    /** 默认连接超时时间（毫秒） */
    private static final int DEFAULT_CONNECT_TIMEOUT = 5000;
    /** 默认读取超时时间（毫秒） */
    private static final int DEFAULT_READ_TIMEOUT = 10000;

    // ===================== 【底层通用私有公共方法 - 全局复用】 =====================

    /**
     * 构建 Basic Auth 认证请求头 Value
     * <p>
     * 公共方法，供其他服务类复用（如 PrometheusRemoteWriterServiceImpl）
     *
     * @param username 用户名
     * @param password 密码
     * @return 编码后的 Authorization 值（如 "Basic dXNlcjpwYXNz"），为空则返回 null
     */
    public static String buildBasicAuth(String username, String password) {
        if (username == null || username.trim().isEmpty()
                || password == null || password.trim().isEmpty()) {
            return null;
        }
        String credentials = username + ":" + password;
        byte[] encodeBytes = Base64.getEncoder().encode(credentials.getBytes(StandardCharsets.UTF_8));
        return "Basic " + new String(encodeBytes, StandardCharsets.UTF_8);
    }

    /**
     * 读取响应流，返回原始字符串
     * @param connection 连接对象
     * @return 响应全文
     */
    private static String readResponse(HttpURLConnection connection) throws Exception {
        int responseCode = connection.getResponseCode();
        InputStream stream = responseCode >= 200 && responseCode < 300
                ? connection.getInputStream()
                : connection.getErrorStream();

        if (stream == null) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }

    /**
     * 统一设置连接基础参数 + Basic Auth
     * @param connection 连接对象
     * @param auth Basic Auth 头内容（可为null）
     */
    private static void setCommonConnectionProps(HttpURLConnection connection, String auth) {
        connection.setConnectTimeout(DEFAULT_CONNECT_TIMEOUT);
        connection.setReadTimeout(DEFAULT_READ_TIMEOUT);
        if (auth != null) {
            connection.setRequestProperty("Authorization", auth);
        }
    }

    /**
     * 写入 POST 请求体
     * @param connection 连接对象
     * @param body 请求体字符串
     * @param contentType 内容类型
     */
    private static void writePostBody(HttpURLConnection connection, String body, String contentType) throws Exception {
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", contentType);
        byte[] bodyBytes = body == null ? new byte[0] : body.getBytes(StandardCharsets.UTF_8);
        connection.setRequestProperty("Content-Length", String.valueOf(bodyBytes.length));

        try (OutputStream os = connection.getOutputStream()) {
            os.write(bodyBytes);
            os.flush();
        }
    }

    /**
     * 校验响应状态码，非2xx直接抛异常
     * @param responseCode 响应码
     * @param responseBody 响应体
     * @param requestType 请求类型（GET/POST）用于日志
     */
    private static void checkResponseCode(int responseCode, String responseBody, String requestType) {
        if (responseCode < 200 || responseCode >= 300) {
            throw new RuntimeException(requestType + " request failed, status=" + responseCode + ", body=" + responseBody);
        }
    }

    // ===================== 【通用顶层请求方法】 =====================

    /**
     * 通用HTTP请求，返回JSONObject
     * @param method 请求方式 GET/POST
     * @param requestUrl 请求地址
     * @param requestBody 请求体
     * @param contentType 内容类型
     * @param username BasicAuth用户名
     * @param password BasicAuth密码
     * @return 解析后的JSONObject
     */
    public static JSONObject executeRequest(String method, String requestUrl, String requestBody,
                                            String contentType, String username, String password) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(requestUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod(method);
            connection.setRequestProperty("Accept", "application/json");

            // 基础配置 + 认证
            String auth = buildBasicAuth(username, password);
            setCommonConnectionProps(connection, auth);

            // POST 写入请求体
            if ("POST".equals(method)) {
                writePostBody(connection, requestBody, contentType);
            }

            // 读取响应 & 校验状态
            String respBody = readResponse(connection);
            int code = connection.getResponseCode();
            checkResponseCode(code, respBody, method);

            return JSON.parseObject(respBody);
        } catch (Exception e) {
            log.error("HTTP {} request failed, url={}", method, requestUrl, e);
            throw new RuntimeException("HTTP " + method + " request failed", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // ===================== 【业务快捷方法 - 表单POST / JSON POST】 =====================

    /**
     * 表单POST（application/x-www-form-urlencoded）返回JSONObject，无认证
     */
    public static JSONObject doPostForm(String requestUrl, String requestBody) {
        return doPostForm(requestUrl, requestBody, null, null);
    }

    /**
     * 表单POST（application/x-www-form-urlencoded）返回JSONObject，支持Basic Auth
     *
     * @param requestUrl  请求地址
     * @param requestBody 请求体
     * @param username    Basic Auth用户名（可为null，表示不发送认证头）
     * @param password    Basic Auth密码（可为null）
     * @return 解析后的JSONObject
     */
    public static JSONObject doPostForm(String requestUrl, String requestBody, String username, String password) {
        return executeRequest("POST", requestUrl, requestBody,
                "application/x-www-form-urlencoded; charset=UTF-8", username, password);
    }

    /**
     * JSON格式POST，无认证，返回是否成功
     */
    public static boolean postJson(String requestUrl, String jsonBody) {
        return postJson(requestUrl, jsonBody, null, null);
    }

    /**
     * JSON格式POST，支持Basic Auth，返回是否成功
     */
    public static boolean postJson(String requestUrl, String jsonBody, String username, String password) {
        HttpURLConnection connection = null;
        final String contentType = "application/json; charset=UTF-8";
        try {
            URL url = new URL(requestUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");

            String auth = buildBasicAuth(username, password);
            setCommonConnectionProps(connection, auth);
            writePostBody(connection, jsonBody, contentType);

            int responseCode = connection.getResponseCode();
            if (responseCode >= 200 && responseCode < 300) {
                return true;
            }
            // 读取错误信息
            String errorBody = readResponse(connection);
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

    // ===================== 【二进制POST请求 - 支持Protobuf/Snappy等非JSON格式】 =====================

    /**
     * 二进制POST请求，支持自定义请求头、Basic Auth、重试机制
     * <p>
     * 适用于非JSON格式的HTTP POST场景，如 Prometheus Remote Write（Protobuf + Snappy压缩）等。
     * 与 {@link #postJson} 的区别：
     * <ul>
     *   <li>请求体为 byte[] 而非 String，支持二进制数据</li>
     *   <li>支持自定义额外请求头（如 Content-Encoding、X-Prometheus-Remote-Write-Version）</li>
     *   <li>内置重试机制，失败后自动重试</li>
     * </ul>
     *
     * @param requestUrl   完整请求地址
     * @param body         请求体字节数组
     * @param contentType  Content-Type（如 "application/x-protobuf"）
     * @param extraHeaders 额外请求头（可为null），如 Content-Encoding: snappy
     * @param username     Basic Auth用户名（可为null）
     * @param password     Basic Auth密码（可为null）
     * @param maxRetry     最大重试次数（最小为1）
     * @return true-推送成功，false-推送失败（含重试耗尽）
     */
    public static boolean postBinary(String requestUrl, byte[] body, String contentType,
                                     Map<String, String> extraHeaders,
                                     String username, String password, int maxRetry) {
        if (maxRetry < 1) {
            maxRetry = 1;
        }
        for (int attempt = 1; attempt <= maxRetry; attempt++) {
            HttpURLConnection connection = null;
            try {
                URL url = new URL(requestUrl);
                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(DEFAULT_CONNECT_TIMEOUT);
                connection.setReadTimeout(DEFAULT_READ_TIMEOUT);
                connection.setDoOutput(true);

                // Content-Type + Content-Length
                connection.setRequestProperty("Content-Type", contentType);
                connection.setRequestProperty("Content-Length", String.valueOf(body.length));

                // 额外请求头（如 Content-Encoding、X-Prometheus-Remote-Write-Version）
                if (extraHeaders != null) {
                    for (Map.Entry<String, String> entry : extraHeaders.entrySet()) {
                        connection.setRequestProperty(entry.getKey(), entry.getValue());
                    }
                }

                // Basic Auth
                String auth = buildBasicAuth(username, password);
                if (auth != null) {
                    connection.setRequestProperty("Authorization", auth);
                }

                // 写入二进制请求体
                try (OutputStream os = connection.getOutputStream()) {
                    os.write(body);
                    os.flush();
                }

                // 检查响应
                int responseCode = connection.getResponseCode();
                if (responseCode >= 200 && responseCode < 300) {
                    log.info("POST binary success, url={}, responseCode={}", requestUrl, responseCode);
                    return true;
                }
                // 非成功响应，记录错误信息
                String errorBody = readResponse(connection);
                log.warn("POST binary failed, url={}, status={}, attempt={}/{}, body={}",
                        requestUrl, responseCode, attempt, maxRetry, errorBody);
            } catch (Exception e) {
                log.error("POST binary exception, url={}, attempt={}/{}", requestUrl, attempt, maxRetry, e);
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }
        log.error("POST binary failed after {} retries, url={}", maxRetry, requestUrl);
        return false;
    }

    /**
     * 二进制POST请求（无认证，无重试）
     * <p>
     * 快捷方法，等效于 {@code postBinary(url, body, contentType, null, null, null, 1)}
     *
     * @param requestUrl  完整请求地址
     * @param body        请求体字节数组
     * @param contentType Content-Type
     * @return true-推送成功，false-推送失败
     */
    public static boolean postBinary(String requestUrl, byte[] body, String contentType) {
        return postBinary(requestUrl, body, contentType, null, null, null, 1);
    }

    // ===================== 【GET 请求系列】 =====================

    /**
     * GET 请求，返回JSONObject（无认证）
     */
    public static JSONObject doGet(String requestUrl) {
        return doGet(requestUrl, null, null);
    }

    /**
     * GET 请求，返回JSONObject（支持Basic Auth）
     */
    public static JSONObject doGet(String requestUrl, String username, String password) {
        return executeRequest("GET", requestUrl, null, null, username, password);
    }

    /**
     * GET 请求，返回原始字符串（无认证）
     */
    public static String doGetString(String requestUrl) {
        return doGetString(requestUrl, null, null);
    }

    /**
     * GET 请求，返回原始字符串（支持Basic Auth）
     */
    public static String doGetString(String requestUrl, String username, String password) {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(requestUrl);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("Accept", "application/json, text/plain, */*");

            String auth = buildBasicAuth(username, password);
            setCommonConnectionProps(connection, auth);

            String respBody = readResponse(connection);
            int code = connection.getResponseCode();
            checkResponseCode(code, respBody, "GET");

            return respBody;
        } catch (Exception e) {
            log.error("GET string request failed, url={}", requestUrl, e);
            throw new RuntimeException("GET request failed", e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    // ===================== 【URL 拼接工具】 =====================

    /**
     * 拼接完整请求URL，自动处理首尾斜杠与查询参数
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
