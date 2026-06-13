package com.nari.cap.domain.operationCenter.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 趋势图数据VO
 * <p>
 * 封装折线图所需的完整数据，
 * 包含 X 轴日期列表和多指标序列列表。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrendDataVO {

    /** X轴日期列表，如 ["06-03", "06-04", "06-05"] */
    private List<String> dates;

    /** 多指标序列列表 */
    private List<TrendSeriesVO> series;
}
