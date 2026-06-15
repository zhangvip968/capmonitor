package com.nari.cap.domain.operationCenter.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 总体统计卡片VO
 * <p>
 * 用于全网/省市页面头部指标卡片展示，
 * 包含指标当前值、较上周变化率、峰值时段等。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OverallStatVO {

    /** 指标英文名称 */
    private String metricName;

    /** 指标中文名称 */
    private String metricChnName;

    /** 当前采样值 */
    private Double value;

    /** 指标单位，如 "%" */
    private String unit;

    /** 较上周变化率，如 6.2 表示上升 6.2%，-2.3 表示下降 2.3% */
    private Double changeRate;

    /** 峰值时段，如 "14:00-16:00"，非峰值指标可为空 */
    private String peakTime;
}
