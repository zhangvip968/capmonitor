package com.nari.cap.infrastructure.adapter.repository;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.nari.cap.domain.prometheus.adapter.repository.IPromMetricLibRepository;
import com.nari.cap.domain.prometheus.model.entity.PromMetricLibEntity;
import com.nari.cap.infrastructure.dao.PromMetricLibMapper;
import com.nari.cap.infrastructure.dao.po.PromMetricLibPO;
import org.springframework.stereotype.Repository;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Prometheus指标库仓储实现
 * <p>
 * 实现 {@link com.nari.cap.domain.prometheus.adapter.repository.IPromMetricLibRepository} 接口，
 * 负责从数据库读取 prom_metric_lib 表数据，并将PO转换为领域实体。
 * <p>
 * 核心职责：
 * <ul>
 *   <li>查询启用状态的指标配置列表</li>
 *   <li>按区域+指标名精确查询</li>
 *   <li>PO → Entity 转换，特别是将JSONB字符串解析为Map</li>
 * </ul>
 *
 * @see com.nari.cap.domain.prometheus.adapter.repository.IPromMetricLibRepository
 */
@Repository
public class PromMetricLibRepository implements IPromMetricLibRepository {

    @Resource
    private PromMetricLibMapper promMetricLibMapper;

    /**
     * 查询所有启用状态的指标配置
     * <p>
     * 从 prom_metric_lib 表查询 status=1 的记录，逐一转换为领域实体。
     *
     * @return 启用状态的指标实体列表，不会返回null
     */
    @Override
    public List<PromMetricLibEntity> queryEnabledMetrics() {
        List<PromMetricLibPO> poList = promMetricLibMapper.queryEnabledMetrics();
        if (poList == null || poList.isEmpty()) {
            return new ArrayList<>();
        }
        List<PromMetricLibEntity> entities = new ArrayList<>(poList.size());
        for (PromMetricLibPO po : poList) {
            entities.add(convertToEntity(po));
        }
        return entities;
    }

    /**
     * 根据区域和指标名查询指标配置
     *
     * @param region     网省编码
     * @param metricName 指标英文名称
     * @return 指标实体，不存在时返回null
     */
    @Override
    public PromMetricLibEntity queryByRegionAndMetricName(String region, String metricName) {
        PromMetricLibPO po = promMetricLibMapper.queryByRegionAndMetricName(region, metricName);
        return po == null ? null : convertToEntity(po);
    }

    /**
     * 根据区域和多个指标名批量查询指标配置
     *
     * @param region      网省编码
     * @param metricNames 指标英文名称列表
     * @return 匹配的指标实体列表，不会返回null
     */
    @Override
    public List<PromMetricLibEntity> queryByRegionAndMetricNames(String region, List<String> metricNames) {
        if (metricNames == null || metricNames.isEmpty()) {
            return new ArrayList<>();
        }
        List<PromMetricLibPO> poList = promMetricLibMapper.queryByRegionAndMetricNames(region, metricNames);
        if (poList == null || poList.isEmpty()) {
            return new ArrayList<>();
        }
        List<PromMetricLibEntity> entities = new ArrayList<>(poList.size());
        for (PromMetricLibPO po : poList) {
            entities.add(convertToEntity(po));
        }
        return entities;
    }

    /**
     * 根据区域查询所有启用的指标配置
     *
     * @param region 网省编码
     * @return 该区域启用状态的指标实体列表，不会返回null
     */
    @Override
    public List<PromMetricLibEntity> queryEnabledByRegion(String region) {
        List<PromMetricLibPO> poList = promMetricLibMapper.queryEnabledByRegion(region);
        if (poList == null || poList.isEmpty()) {
            return new ArrayList<>();
        }
        List<PromMetricLibEntity> entities = new ArrayList<>(poList.size());
        for (PromMetricLibPO po : poList) {
            entities.add(convertToEntity(po));
        }
        return entities;
    }

    /**
     * PO转Entity
     * <p>
     * 将数据库PO对象转换为领域实体，核心处理逻辑：
     * <ul>
     *   <li>labels字段：JSONB字符串 → Map&lt;String, String&gt;</li>
     *   <li>labelNameMap字段：JSONB字符串 → Map&lt;String, String&gt;</li>
     * </ul>
     *
     * @param po 数据库PO对象
     * @return 领域实体
     */
    private PromMetricLibEntity convertToEntity(PromMetricLibPO po) {
        Map<String, String> labels = parseJsonToMap(po.getLabels());
        Map<String, String> labelNameMap = parseJsonToMap(po.getLabelNameMap());

        return PromMetricLibEntity.builder()
                .id(po.getId())
                .region(po.getRegion())
                .metricName(po.getMetricName())
                .metricChnName(po.getMetricChnName())
                .promql(po.getPromql())
                .unit(po.getUnit())
                .metricType(po.getMetricType())
                .businessDomain(po.getBusinessDomain())
                .level(po.getLevel())
                .labels(labels)
                .labelNameMap(labelNameMap)
                .status(po.getStatus())
                .hqMetricCode(po.getHqMetricCode())
                .build();
    }

    /**
     * 将JSON字符串解析为Map
     * <p>
     * 用于处理数据库中JSONB类型的字段（labels、label_name_map），
     * 将其从String解析为Map&lt;String, String&gt;。
     * 当JSON为null、空字符串或解析失败时，返回空Map而非null。
     *
     * @param json JSON格式字符串，如 '{"instance":"实例","job":"任务"}'
     * @return 解析后的Map，不会返回null
     */
    private Map<String, String> parseJsonToMap(String json) {
        if (json == null || json.trim().isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            return JSON.parseObject(json, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }
}
