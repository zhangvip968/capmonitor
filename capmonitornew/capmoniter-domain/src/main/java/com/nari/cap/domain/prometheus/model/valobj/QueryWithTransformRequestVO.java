package com.nari.cap.domain.prometheus.model.valobj;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 带指标名/标签名替换的查询请求参数
 * <p>
 * 封装前端调用转换查询接口时需要传递的参数，包括：
 * <ul>
 *   <li>基本查询参数：metricName、region、time</li>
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
public class QueryWithTransformRequestVO {

    @Schema(description = "指标英文名称，对应 prom_metric_lib 表中的 metric_name", example = "cpu_utilization")
    private String metricName;

    @Schema(description = "网省编码，如 all、110000（北京市）", example = "all")
    private String region;

    @Schema(description = "查询时间戳（可选），Unix秒级时间戳，不传时使用Prometheus服务端当前时间")
    private String time;

    @Schema(description = "PromQL变量映射（可选），key为变量名（不含$前缀），value为替换值。例如 {\"cluster\":\"prod-cluster\", \"host_name\":\"node1|node2\"}。替换时支持 $key 和 ${key} 两种格式")
    private Map<String, String> variables;
}
