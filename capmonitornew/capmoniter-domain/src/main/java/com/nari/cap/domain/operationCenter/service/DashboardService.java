package com.nari.cap.domain.operationCenter.service;

import com.nari.cap.domain.operationCenter.model.valobj.*;

import java.util.List;

/**
 * 运营中心仪表盘服务
 */
public interface DashboardService {

    NationalDashboardVO queryNationalDashboard(String start, String end, String step);

    ProvinceDashboardVO queryProvinceDashboard(String regionCode, String start, String end, String step, String pool);

    /**
     * 查询全网总体统计数据（5个核心指标卡片）
     * <p>
     * 查询默认全网数据，不跟前端传的区域发生改变。
     * 根据时间区间查询指标数据，end 作为即时查询的评估时间点。
     *
     * @param start 开始时间
     * @param end   结束时间，用作即时查询的评估时间点
     * @param step  步长，可为空，为空时默认 "1d"
     * @return 5个指标的统计卡片列表
     */
    List<OverallStatVO> queryOverallStats(String regionCode, String start, String end, String step);

    /**
     * 查询资源池列表
     * <p>
     * 返回所有可用的算力资源池信息，供前端下拉选择使用。
     * 当前为写死数据，后续可扩展为数据库动态配置。
     *
     * @return 资源池列表
     */
    List<ResourcePoolVO> queryResourcePools();

}
