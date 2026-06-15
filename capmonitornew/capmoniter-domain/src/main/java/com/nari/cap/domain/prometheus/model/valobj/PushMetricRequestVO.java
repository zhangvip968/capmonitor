package com.nari.cap.domain.prometheus.model.valobj;

import io.swagger.v3.oas.annotations.media.Schema;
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

    @Schema(description = "网省编码，如 all、110000（北京市）", example = "all")
    private String region;

    @Schema(description = "指标英文名称，对应 prom_metric_lib 表中的 metric_name", example = "cpu_utilization")
    private String metricName;

    @Schema(description = "开始时间，Unix秒级时间戳")
    private String start;

    @Schema(description = "结束时间，Unix秒级时间戳")
    private String end;

    @Schema(description = "步长，如 1m、5m、1h，Prometheus区间查询的采样间隔")
    private String step;

    @Schema(description = "PromQL变量映射（可选），key为变量名（不含$前缀），value为替换值。例如 {\"cluster\":\"prod-cluster\"}")
    private Map<String, String> variables;
}
