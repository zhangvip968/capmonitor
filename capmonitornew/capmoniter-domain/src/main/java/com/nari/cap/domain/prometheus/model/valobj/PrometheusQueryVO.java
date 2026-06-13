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
public class PrometheusQueryVO {

    @Schema(description = "PromQL查询语句（可选，与metricName二选一）")
    private String query;

    @Schema(description = "指标英文名称，对应 prom_metric_lib 表中的 metric_name")
    private String metricName;

    @Schema(description = "网省编码，如 all、110000（北京市）")
    private String regionCode;

    @Schema(description = "查询时间戳（可选），Unix秒级时间戳，不传时使用服务端当前时间")
    private String time;

    @Schema(description = "步长（可选），如 1m、5m")
    private String step;

}