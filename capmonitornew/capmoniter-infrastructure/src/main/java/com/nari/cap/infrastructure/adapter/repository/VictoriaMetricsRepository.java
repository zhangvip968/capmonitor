package com.nari.cap.infrastructure.adapter.repository;

import com.nari.cap.domain.prometheus.adapter.repository.IVictoriaMetricsRepository;
import com.nari.cap.infrastructure.common.HttpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

/**
 * VictoriaMetrics数据推送仓储实现
 * <p>
 * 实现 {@link com.nari.cap.domain.prometheus.adapter.repository.IVictoriaMetricsRepository} 接口，
 * 通过HTTP POST将JSON行格式数据推送到VictoriaMetrics的数据导入端点。
 * <p>
 * 数据格式遵循VictoriaMetrics官方文档定义的JSON行格式：
 * <pre>
 * {"metric":{"__name__":"metric_name","label1":"value1"},"values":[1,2.3],"timestamps":[1549891472010,1549891487724]}
 * </pre>
 * <p>
 * 支持两种部署模式的URL配置：
 * <ul>
 *   <li>单节点模式：base-url = http://10.149.157.101:8427，import-path = /api/v1/import</li>
 *   <li>集群模式：base-url = http://10.149.157.101:8427，import-path = /insert/0/prometheus/api/v1/import</li>
 * </ul>
 * <p>
 * 配置项：
 * <ul>
 *   <li>victoriametrics.base-url - VictoriaMetrics服务地址，默认 http://10.149.157.101:8427</li>
 *   <li>victoriametrics.import-path - 数据导入API路径，默认 /insert/0/prometheus/api/v1/import</li>
 *   <li>victoriametrics.username - Basic Auth用户名（可选，默认空）</li>
 *   <li>victoriametrics.password - Basic Auth密码（可选，默认空）</li>
 * </ul>
 *
 * @see com.nari.cap.infrastructure.common.HttpUtil#postJson
 */
@Slf4j
@Repository
public class VictoriaMetricsRepository implements IVictoriaMetricsRepository {

    /**
     * VictoriaMetrics JSON数据导入API路径（集群模式）
     * <p>
     * 对应VictoriaMetrics集群版的数据导入路径，格式为 /insert/{accountID}/prometheus/api/v1/import。
     * accountID为0表示默认租户。
     * <p>
     * 如果使用单节点版VictoriaMetrics，可配置为 /api/v1/import
     */
    @Value("${victoriametrics.import-path:/insert/0/prometheus/api/v1/import}")
    private String importApiPath;

    /** VictoriaMetrics服务基础URL，通过配置项 victoriametrics.base-url 设置 */
    @Value("${victoriametrics.base-url:http://10.149.157.101:58427}")
    private String victoriaMetricsBaseUrl;

    /** Basic Auth用户名，通过配置项 victoriametrics.username 设置，用于HTTP Basic Authentication认证 */
    @Value("${victoriametrics.username:foo}")
    private String username;

    /** Basic Auth密码，通过配置项 victoriametrics.password 设置，用于HTTP Basic Authentication认证 */
    @Value("${victoriametrics.password:bar}")
    private String password;

    /**
     * 推送JSON行格式数据到VictoriaMetrics
     * <p>
     * 调用 {@link com.nari.cap.infrastructure.common.HttpUtil#postJson} 发送HTTP POST请求，
     * Content-Type为application/json，将转换后的指标数据导入到VictoriaMetrics中。
     * <p>
     * 推送流程：
     * <ol>
     *   <li>拼接完整URL：base-url + import-path</li>
     *   <li>POST JSON数据到目标URL</li>
     *   <li>根据HTTP响应状态码判断成功/失败</li>
     * </ol>
     *
     * @param jsonLines JSON行格式数据，每行一个JSON对象
     * @return true-推送成功，false-推送失败
     */
    @Override
    public boolean pushJsonData(String jsonLines) {
        String requestUrl = HttpUtil.buildRequestUrl(victoriaMetricsBaseUrl, importApiPath, null);
        log.info("Pushing data to VictoriaMetrics, url={}", requestUrl);
        // 调用带Basic Auth的postJson方法，用户名/密码为空时不添加认证头
        boolean success = HttpUtil.postJson(requestUrl, jsonLines, username, password);
        if (success) {
            log.info("Push data to VictoriaMetrics success");
        } else {
            log.error("Push data to VictoriaMetrics failed");
        }
        return success;
    }
}
