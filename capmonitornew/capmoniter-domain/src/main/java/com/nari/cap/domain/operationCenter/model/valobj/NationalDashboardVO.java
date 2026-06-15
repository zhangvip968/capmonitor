package com.nari.cap.domain.operationCenter.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 全网页面仪表盘数据VO
 * <p>
 * 封装全网页面所需的全部数据：
 * <ul>
 *   <li>overallStats — 总体统计（头部5个指标卡片）</li>
 *   <li>trend — 算力运行趋势（折线图）</li>
 *   <li>provinceRanking — 二级单位算力利用率排名（柱状图）</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NationalDashboardVO {

    /** 总体统计卡片列表 */
    private List<OverallStatVO> overallStats;

    /** 算力运行趋势数据 */
    private TrendDataVO trend;

    /** 二级单位算力利用率排名 */
    private List<ProvinceRankingVO> provinceRanking;
}
