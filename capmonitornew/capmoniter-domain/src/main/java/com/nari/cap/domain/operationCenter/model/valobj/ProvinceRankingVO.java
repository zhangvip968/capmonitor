package com.nari.cap.domain.operationCenter.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 省市排名VO
 * <p>
 * 用于全网页面二级单位算力利用率柱状图，
 * 包含省份编码、名称、利用率、排名以及各指标明细。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvinceRankingVO {

    /** 省份编码，如 "110000" */
    private String provinceCode;

    /** 省份名称，如 "北京市" */
    private String provinceName;

    /**
     * 算力平均利用率（所有CPO指标的均值），用于排序。
     * 与 metrics.coreRateAvg 保持一致。
     */
    private Double value;

    /** 排名，按利用率降序 */
    private Integer rank;

    /**
     * 各指标利用率明细，key 为 camelCase 指标键，value 为利用率（%）。
     * 无数据时对应指标补 0.0。
     * 示例：{"coreRateAvg":70.9,"coreRateWorkAvg":78.6,...}
     */
    @Builder.Default
    private Map<String, Double> metrics = new LinkedHashMap<>();
}
