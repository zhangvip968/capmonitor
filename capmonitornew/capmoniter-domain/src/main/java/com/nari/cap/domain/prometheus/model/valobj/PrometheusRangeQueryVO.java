package com.nari.cap.domain.prometheus.model.valobj;


import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrometheusRangeQueryVO {

    @Schema(description = "PromQL查询语句（可选，与metricName二选一）")
    private String query;

    @Schema(description = "指标英文名称，对应 prom_metric_lib 表中的 metric_name")
    private String metricName;

    @Schema(description = "网省编码，如 all、110000（北京市）")
    private String regionCode;

    @Schema(description = "开始时间，Unix秒级时间戳")
    private String start;

    @Schema(description = "结束时间，Unix秒级时间戳")
    private String end;

    @Schema(description = "步长数值，如 1、5、30")
    private String step;

    @Schema(description = "步长单位: s(秒)/m(分钟)/h(小时)/d(天)/w(周)/y(年)")
    private String stepUnit;

    /**
     * 新增数据来源
     */
    @Schema(description = "数据来源，如 80-rgzn-prometheus、11-npu-prometheus,6-xiaozhi-prometheus", example = "80-rgzn-prometheus")
    private String dataSourceCode;

}