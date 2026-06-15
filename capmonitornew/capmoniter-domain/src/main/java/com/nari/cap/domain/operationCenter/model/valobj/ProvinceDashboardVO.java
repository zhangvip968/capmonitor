package com.nari.cap.domain.operationCenter.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 省市页面仪表盘数据VO
 * <p>
 * 封装省市页面所需的全部数据：
 * <ul>
 *   <li>overallStats — 总体统计（头部5个指标卡片）</li>
 *   <li>overallTrend — 算力总体运行趋势（折线图）</li>
 *   <li>poolTrend — 算力资源池运行趋势（折线图，按资源池分类）</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvinceDashboardVO {

    /** 总体统计卡片列表 */
    private List<OverallStatVO> overallStats;

    /** 算力总体运行趋势 */
    private TrendDataVO overallTrend;

    /** 算力资源池运行趋势 */
    private TrendDataVO poolTrend;
}
