package com.nari.cap.domain.prometheus.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvinceMetricsRequestVO {

    /** 指标英文名称列表，对应 prom_metric_lib 表中的 metric_name */
    private List<ProvinceMetricsQueryVO> metricNames;

    /** 网省编码，如 "all"、"110000"（北京市） */
    private String region;

    /** 查询时间戳（可选），不传时使用 VictoriaMetrics 服务端当前时间 */
    private String time;

}
