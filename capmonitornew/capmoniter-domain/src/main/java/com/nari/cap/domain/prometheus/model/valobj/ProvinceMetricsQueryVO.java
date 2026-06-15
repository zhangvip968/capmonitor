package com.nari.cap.domain.prometheus.model.valobj;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

@Data
public class ProvinceMetricsQueryVO {

    @Schema(description = "指标英文名称，对应 prom_metric_lib 表中的 metric_name", example = "cpu_utilization")
    private String metricName;

    @Schema(description = "该指标的 PromQL 变量映射（可选），key为变量名，value为替换值")
    private Map<String, String> variables;
}
