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
 * 通用HTTP请求工具，支持GET/POST、表单/JSON、Basic Auth、多格式响应返回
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
     * @param username 用户名
     * @param password 密码
     * @return 编码后的 Authorization 值，为空则返回 null
     */
    private static String buildBasicAuth(String username, String password) {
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
     * 表单POST（application/x-www-form-urlencoded）返回JSONObject
     */
    public static JSONObject doPostForm(String requestUrl, String requestBody) {
        return executeRequest("POST", requestUrl, requestBody,
                "application/x-www-form-urlencoded; charset=UTF-8", null, null);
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