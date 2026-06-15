package com.nari.cap.domain.operationCenter.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 趋势图单个时间点VO
 * <p>
 * 每个点包含一个时间标签和该时刻所有指标的利用率值。
 * 某指标在该时刻无数据时，值默认为 0.0。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrendPointVO {

    /** 时间标签，如 "06-03"、"2025-12-31"、"14:30" */
    private String time;

    /**
     * 各指标利用率，key 为指标英文名，value 为利用率值（单位 %）。
     * 缺失指标统一填 0.0。
     */
    @Builder.Default
    private Map<String, Double> metrics = new LinkedHashMap<>();
}
