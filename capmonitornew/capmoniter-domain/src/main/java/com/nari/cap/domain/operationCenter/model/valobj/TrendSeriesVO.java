package com.nari.cap.domain.operationCenter.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 趋势图单条序列VO
 * <p>
 * 用于折线图中的单条指标序列，
 * 包含指标名称和按日期排列的采样值列表。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrendSeriesVO {

    /** 指标英文名称 */
    private String metricName;

    /** 指标中文名称（图例展示） */
    private String metricChnName;

    /** 按日期顺序排列的采样值列表 */
    private List<Double> values;
}
