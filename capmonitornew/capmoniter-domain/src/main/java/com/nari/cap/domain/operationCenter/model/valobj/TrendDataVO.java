package com.nari.cap.domain.operationCenter.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 趋势图数据VO
 * <p>
 * 封装折线图所需的完整数据：
 * <ul>
 *   <li>dates / series：原始按指标分列数据，兼容旧格式</li>
 *   <li>points：新格式，每个点含时间 + 所有指标利用率，缺失指标补0</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrendDataVO {

    /** X轴日期/时间列表，如 ["06-03", "2025-12-31", "14:30"] */
    private List<String> dates;

    /** 多指标序列列表（按指标分列） */
    private List<TrendSeriesVO> series;

    /**
     * 按时间点聚合的趋势数据。
     * 每个点包含时间标签和所有5个指标的利用率值，缺失时为0.0。
     * 前端优先使用此字段渲染趋势图。
     */
    private List<TrendPointVO> points;
}
