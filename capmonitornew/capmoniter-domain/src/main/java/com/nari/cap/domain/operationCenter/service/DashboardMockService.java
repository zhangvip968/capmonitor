package com.nari.cap.domain.operationCenter.service;

import com.nari.cap.domain.operationCenter.model.valobj.OverallStatVO;
import com.nari.cap.domain.operationCenter.model.valobj.ProvinceRankingVO;
import com.nari.cap.domain.operationCenter.model.valobj.TrendSeriesVO;
import com.nari.cap.domain.prometheus.enums.ComputePowerMetricEnum;

import java.util.List;

/**
 * 仪表盘 Mock 数据服务
 * <p>
 * 提供运营中心仪表盘各模块的模拟数据生成能力，
 * 当真实数据源不可用时用于页面降级展示。
 * <p>
 * 使用方式：确保 {@link com.nari.cap.domain.operationCenter.service.impl.DashboardMockServiceImpl}
 * 上 @Service 未被注释即可启用 Mock；注释掉则禁用 Mock，查询不到真实数据时返回空值。
 *
 * @see com.nari.cap.domain.operationCenter.service.impl.DashboardMockServiceImpl
 */
public interface DashboardMockService {

    /**
     * 生成单个指标的模拟当前值
     *
     * @param metric 指标枚举
     * @return 模拟值
     */
    double generateMockValue(ComputePowerMetricEnum metric);

    /**
     * 生成模拟峰值时段
     *
     * @return 如 "14:00-16:00"
     */
    String generateMockPeakTime();

    /**
     * 生成趋势图模拟数据
     *
     * @param size   数据点数量
     * @param metric 指标枚举
     * @return 模拟值列表
     */
    List<Double> generateMockTrendValues(int size, ComputePowerMetricEnum metric);

    /**
     * 生成模拟省市排名数据
     *
     * @return 省市排名列表（未排序）
     */
    List<ProvinceRankingVO> generateMockProvinceRanking();

    /**
     * 生成总体统计卡片的 Mock VO
     *
     * @param metric 指标枚举
     * @return 总体统计 VO
     */
    OverallStatVO generateMockOverallStat(ComputePowerMetricEnum metric);

    /**
     * 生成趋势序列的 Mock VO
     *
     * @param metric 指标枚举
     * @param size   数据点数量
     * @return 趋势序列 VO
     */
    TrendSeriesVO generateMockTrendSeries(ComputePowerMetricEnum metric, int size);
}
