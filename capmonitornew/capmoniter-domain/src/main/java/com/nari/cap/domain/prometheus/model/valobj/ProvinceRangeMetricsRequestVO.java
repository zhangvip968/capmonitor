package com.nari.cap.domain.prometheus.model.valobj;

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

    /** 指标查询列表，每个元素包含指标名和该指标的 PromQL 变量映射 */
    private List<ProvinceMetricsQueryVO> metricNames;

    /** 网省编码，如 "all"、"110000"（北京市） */
    private String region;

    /**
     * 时间范围类型
     * <ul>
     *   <li>"7d"  — 近7天</li>
     *   <li>"1m"  — 近1月</li>
     *   <li>"6m"  — 近6月</li>
     *   <li>"custom" — 自定义，需传 start/end</li>
     * </ul>
     */
    private String rangeType;

    /** 步长，如 "1h"、"5m"、"1d" */
    private String step;

    /** 自定义开始时间戳（秒），rangeType=custom 时必填 */
    private String start;

    /** 自定义结束时间戳（秒），rangeType=custom 时必填 */
    private String end;
}
