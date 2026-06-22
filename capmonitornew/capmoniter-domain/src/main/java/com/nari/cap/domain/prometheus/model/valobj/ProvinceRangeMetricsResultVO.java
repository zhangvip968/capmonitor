package com.nari.cap.domain.prometheus.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 省份维度的多指标区间查询聚合结果
 * <p>
 * 每个省份对象包含省份编码、省份名称以及该省份下所有指标的区间采样数据。
 *
 * @see ProvinceMetricRangeDataVO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvinceRangeMetricsResultVO {

    /** 省份编码，如 "110000"（北京市） */
    private String provinceCode;

    /** 省份名称，如 "北京市"，来自 prom_region 表 */
    private String provinceName;

    /** 该省份下的所有指标区间采样数据 */
    private List<ProvinceMetricRangeDataVO> metrics;

    /** 数据来源编码 */
    private String dataSourceCode;

    /** 数据来源名称 */
    private String dataSourceName;
}
