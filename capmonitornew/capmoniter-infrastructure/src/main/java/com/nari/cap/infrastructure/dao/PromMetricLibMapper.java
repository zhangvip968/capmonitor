package com.nari.cap.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nari.cap.domain.metric.model.entity.PromMetricLib;
import com.nari.cap.infrastructure.dao.po.PromMetricLibPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * Prometheus指标库 MyBatis Mapper 接口
 * <p>
 * 对应 prom_metric_lib 表的数据访问层，SQL映射文件位于：
 * mybatis/mapper/prom_metric_lib_mapper.xml
 *
 * @see com.nari.cap.infrastructure.dao.po.PromMetricLibPO
 */
@Mapper
public interface PromMetricLibMapper extends BaseMapper<PromMetricLib> {

    /**
     * 查询所有启用状态的指标配置
     * <p>
     * 查询条件：status = 1（启用）
     * 用于批量获取需要推送到VictoriaMetrics的指标列表
     *
     * @return 启用状态的指标PO列表
     */
    List<PromMetricLibPO> queryEnabledMetrics();

    /**
     * 根据区域编码和指标英文名称精确查询
     * <p>
     * region + metric_name 组成唯一约束，查询结果至多一条
     *
     * @param region     网省编码，如 "all"、"110000"
     * @param metricName 指标英文名称，如 "container_memory_swap"
     * @return 匹配的指标PO，不存在时返回null
     */
    PromMetricLibPO queryByRegionAndMetricName(@Param("region") String region, @Param("metricName") String metricName);

    /**
     * 根据区域编码查询该区域所有启用状态的指标配置
     * <p>
     * 查询条件：status = 1 AND region = #{region}
     * 用于查询某个网省下所有可用的指标配置
     *
     * @param region 网省编码，如 "all"、"110000"
     * @return 该区域启用状态的指标PO列表
     */
    List<PromMetricLibPO> queryEnabledByRegion(@Param("region") String region);

    /**
     * 根据区域编码和多个指标名批量查询
     * <p>
     * 查询条件：status = 1 AND region = #{region} AND metric_name IN (...)
     * 用于批量获取多个指标的配置，替代 for 循环逐条查询。
     *
     * @param region      网省编码，如 "all"、"110000"
     * @param metricNames 指标英文名称列表
     * @return 匹配的指标PO列表，可能为空列表
     */
    List<PromMetricLibPO> queryByRegionAndMetricNames(@Param("region") String region, @Param("metricNames") List<String> metricNames);
}
