package com.nari.cap.domain.prometheus.model.valobj;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 多指标省份区间查询请求参数
 * <p>
 * 支持预设时间范围（近7天/近1月/近半年）和自定义时间范围。
 *
 * @see com.nari.cap.domain.prometheus.service.PrometheusService#queryRangeMetricsByProvinceGrouped
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvinceRangeMetricsRequestVO {

    @Schema(description = "指标查询列表，每个元素包含 metricName 和该指标的 PromQL 变量映射")
    private List<ProvinceMetricsQueryVO> metricNames;

    @Schema(description = "网省编码，如 all、110000（北京市）", example = "all")
    private String region;

    @Schema(description = "时间范围类型: 7d(近7天)/1m(近1月)/6m(近6月)/custom(自定义，需传start/end)", example = "7d")
    private String rangeType;

    @Schema(description = "步长，如 1h、5m、1d", example = "1h")
    private String step;

    @Schema(description = "自定义开始时间戳（秒），rangeType=custom 时必填")
    private String start;

    @Schema(description = "自定义结束时间戳（秒），rangeType=custom 时必填")
    private String end;

    /**
     * 新增数据来源
     */
    @Schema(description = "数据来源，如 80-rgzn-prometheus、11-npu-prometheus,6-xiaozhi-prometheus", example = "80-rgzn-prometheus")
    private String dataSourceCode;
}
