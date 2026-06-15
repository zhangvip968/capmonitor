package com.nari.cap.domain.prometheus.adapter.repository;

import com.nari.cap.domain.prometheus.model.entity.PromMetricLibEntity;

import java.util.List;

/**
 * Prometheus指标库仓储接口
 * <p>
 * 定义对 prom_metric_lib 表的数据访问操作，由基础设施层
 * {@link com.nari.cap.infrastructure.adapter.repository.PromMetricLibRepository} 实现。
 * <p>
 * 主要用途：
 * <ul>
 *   <li>查询所有启用状态的指标配置，用于批量推送到VictoriaMetrics</li>
 *   <li>根据区域和指标名精确查询，用于单指标查询/推送</li>
 * </ul>
 *
 * @see com.nari.cap.infrastructure.adapter.repository.PromMetricLibRepository
 */
public interface IPromMetricLibRepository {

    /**
     * 查询所有启用的指标配置
     * <p>
     * 查询 status=1 的所有 prom_metric_lib 记录，
     * 用于批量将指标数据推送到VictoriaMetrics。
     *
     * @return 启用状态的指标配置列表，不会返回null
     */
    List<PromMetricLibEntity> queryEnabledMetrics();

    /**
     * 根据区域和指标名查询指标配置
     * <p>
     * 通过 region + metric_name 唯一确定一条指标配置。
     * 这两个字段在 prom_metric_lib 表中组成唯一约束。
     *
     * @param region     网省编码，如 "all"、"110000"（北京市）
     * @param metricName 指标英文名称，如 "container_memory_swap"
     * @return 对应的指标配置实体，不存在时返回null
     */
    PromMetricLibEntity queryByRegionAndMetricName(String region, String metricName);

    /**
     * 根据区域查询所有启用的指标配置
     * <p>
     * 查询 status=1 且 region=指定值 的所有 prom_metric_lib 记录，
     * 用于查询某个网省下所有可用的指标配置。
     *
     * @param region 网省编码，如 "all"、"110000"（北京市）
     * @return 该区域启用状态的指标配置列表，不会返回null
     */
    List<PromMetricLibEntity> queryEnabledByRegion(String region);

    /**
     * 根据区域和多个指标名批量查询指标配置
     * <p>
     * 通过 region + metric_name IN (...) 批量查询，替代 for 循环逐条查询。
     * 只返回 status=1 的启用指标。
     *
     * @param region      网省编码，如 "all"、"110000"（北京市）
     * @param metricNames 指标英文名称列表
     * @return 匹配的指标配置实体列表，不会返回null（未匹配到的不会出现在列表中）
     */
    List<PromMetricLibEntity> queryByRegionAndMetricNames(String region, List<String> metricNames);
}
