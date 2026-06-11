package com.nari.cap.domain.prometheus.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 推送指标到VictoriaMetrics的请求参数
 * <p>
 * 封装前端调用推送接口时需要传递的参数，包括：
 * <ul>
 *   <li>基本查询参数：region、metricName、时间范围、步长</li>
 *   <li>PromQL变量映射：用于替换promql中的占位符（如 $cluster、$host_name）</li>
 * </ul>
 * <p>
 * 变量替换示例：
 * <pre>
 *   promql: isolate_container_request_gpu_utilization{node=~"$host_name",prometheus_from=~"$cluster"}
 *   variables: {"host_name":"node1|node2", "cluster":"prod-cluster"}
 *   替换后: isolate_container_request_gpu_utilization{node=~"node1|node2",prometheus_from=~"prod-cluster"}
 * </pre>
 *
 * @see com.nari.cap.domain.prometheus.service.PrometheusService#resolvePromqlVariables
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushMetricRequestVO {

    /** 网省编码，如 "all"、"110000"（北京市） */
    private String region;

    /** 指标英文名称，对应 prom_metric_lib 表中的 metric_name */
    private String metricName;

    /** 开始时间，Prometheus查询的时间范围起点 */
    private String start;

    /** 结束时间，Prometheus查询的时间范围终点 */
    private String end;

    /** 步长，如 "1m"、"5m"，Prometheus区间查询的采样间隔 */
    private String step;

    /**
     * PromQL变量映射（可选）
     * <p>
     * key为变量名（不含$前缀），value为替换值。
     * 例如：{"cluster":"prod-cluster", "host_name":"node1|node2"}
     * <p>
     * 替换时支持两种格式：
     * <ul>
     *   <li>$key - 不带花括号的隐式格式，如 $cluster</li>
     *   <li>${key} - 带花括号的显式格式，如 ${cluster}</li>
     * </ul>
     */
    private Map<String, String> variables;
}
