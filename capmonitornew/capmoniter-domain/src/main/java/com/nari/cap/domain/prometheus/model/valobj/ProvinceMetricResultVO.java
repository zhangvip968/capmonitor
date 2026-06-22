package com.nari.cap.domain.prometheus.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 省份维度的多指标聚合结果
 * <p>
 * 一个省份对象包含省份编码、省份名称（来自 prom_region 表），
 * 以及该省份下所有查询指标的采样数据列表。
 *
 * @see ProvinceMetricDataVO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvinceMetricResultVO {

    /** 省份编码，如 "110000"（北京市） */
    private String provinceCode;

    /** 省份名称，如 "北京市"，来自 prom_region 表；查不到时回退为 provinceCode */
    private String provinceName;

    /** 该省份下的所有指标数据 */
    private List<ProvinceMetricDataVO> metrics;

    /** 数据来源编码 */
    private String dataSourceCode;

    /** 数据来源名称 */
    private String dataSourceName;
}
