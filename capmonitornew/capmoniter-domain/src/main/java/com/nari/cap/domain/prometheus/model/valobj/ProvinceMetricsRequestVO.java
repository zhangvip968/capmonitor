package com.nari.cap.domain.prometheus.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 多指标省份聚合查询请求参数
 * <p>
 * 传入多个指标名和区域编码，从 prom_metric_lib 表中匹配每个指标的 PromQL，
 * 多线程查询 VictoriaMetrics 后，按省份标签聚合返回。
 * <p>
 * 变量替换示例：
 * <pre>
 *   promql: src_cpu_usage{cluster=~"$cluster"}
 *   variables: {"cluster":"prod-cluster"}
 *   替换后: src_cpu_usage{cluster=~"prod-cluster"}
 * </pre>
 *
 * @see com.nari.cap.domain.prometheus.service.PrometheusService#queryMetricsByProvinceGrouped
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvinceMetricsRequestVO {

    /** 指标英文名称列表，对应 prom_metric_lib 表中的 metric_name */
    private List<String> metricNames;

    /** 网省编码，如 "all"、"110000"（北京市） */
    private String region;

    /** 查询时间戳（可选），不传时使用 VictoriaMetrics 服务端当前时间 */
    private String time;

    /**
     * PromQL变量映射（可选）
     * <p>
     * key为变量名（不含$前缀），value为替换值。
     * 例如：{"cluster":"prod-cluster", "host_name":"node1|node2"}
     */
    private Map<String, String> variables;
}
