package com.nari.cap.domain.prometheus.model.valobj;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvinceMetricsRequestVO {

    @Schema(description = "指标查询列表，每个元素包含 metricName 和该指标的 PromQL 变量映射")
    private List<ProvinceMetricsQueryVO> metricNames;

    @Schema(description = "网省编码，如 all、110000（北京市）", example = "all")
    private String region;

    @Schema(description = "查询时间戳（可选），不传时使用 VictoriaMetrics 服务端当前时间")
    private String time;

    @Schema(description = "数据来源，如 80-rgzn-prometheus、11-npu-prometheus,6-xiaozhi-prometheus", example = "80-rgzn-prometheus")
    private String dataSourceCode;

}
