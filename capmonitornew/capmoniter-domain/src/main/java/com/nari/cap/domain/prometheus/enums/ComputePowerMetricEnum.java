package com.nari.cap.domain.prometheus.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 算力运行核心指标枚举
 * <p>
 * 对应 prom_metric_lib 表中配置的算力业务域指标，
 * 用于全网/省市页面统计卡片、趋势图、排名等场景的快速定位。
 * <p>
 * 枚举值与数据库配置的 metric_name 一一对应：
 * <ul>
 *   <li>province-core-rate-avg — 算力平均利用率</li>
 *   <li>province-core-rate-work-avg — 算力平均利用率(工作时段)</li>
 *   <li>province-core-rate-not-work-avg — 算力平均利用率(非工作时段)</li>
 *   <li>province-core-rate-max-avg — 算力峰值利用率</li>
 *   <li>province-memory-avg — 显存平均利用率</li>
 * </ul>
 *
 * @see com.nari.cap.domain.prometheus.service.PrometheusService
 */
@Getter
@AllArgsConstructor
public enum ComputePowerMetricEnum {

    /** 算力平均利用率 */
    CORE_RATE_AVG("province-core-rate-avg", "coreRateAvg", "算力平均利用率", "%", "CPO"),

    /** 算力平均利用率(工作时段) */
    CORE_RATE_WORK_AVG("province-core-rate-work-avg", "coreRateWorkAvg", "算力平均利用率(工作时段)", "%", "CPO"),

    /** 算力平均利用率(非工作时段) */
    CORE_RATE_NOT_WORK_AVG("province-core-rate-not-work-avg", "coreRateNotWorkAvg", "算力平均利用率(非工作时段)", "%", "CPO"),

    /** 算力峰值利用率 */
    CORE_RATE_MAX_AVG("province-core-rate-max-avg", "coreRateMaxAvg", "算力峰值利用率", "%", "CPO"),

    /** 显存平均利用率 */
    MEMORY_AVG("province-memory-avg", "memoryAvg", "显存平均利用率", "%", "CPO");

    /** 指标英文名称，对应 prom_metric_lib.metric_name */
    private final String metricName;

    /**
     * 指标 camelCase 字段键，用于 TrendPointVO.metrics Map 的 key，
     * 符合 Java 命名规范，如 "coreRateAvg"。
     */
    private final String fieldKey;

    /** 指标中文名称，对应 prom_metric_lib.metric_chn_name */
    private final String metricChnName;

    /** 指标单位，对应 prom_metric_lib.unit */
    private final String unit;

    private final String metricType;

    /**
     * 获取所有算力核心指标
     *
     * @return 指标枚举列表，顺序固定
     */
    public static List<ComputePowerMetricEnum> getAll() {
        return Arrays.asList(values());
    }

    /**
     * 根据 metricType 过滤指标枚举列表
     *
     * @param metricType 指标类型，如 "CPO"
     * @return 匹配该类型的指标枚举列表
     */
    public static List<ComputePowerMetricEnum> getByMetricType(String metricType) {
        return Arrays.stream(values())
                .filter(m -> metricType != null && metricType.equals(m.getMetricType()))
                .collect(Collectors.toList());
    }

    /**
     * 根据 metric_name 查找对应枚举
     *
     * @param metricName 指标英文名称
     * @return 匹配到的枚举，未找到时返回 null
     */
    public static ComputePowerMetricEnum fromMetricName(String metricName) {
        if (metricName == null || metricName.trim().isEmpty()) {
            return null;
        }
        for (ComputePowerMetricEnum metric : values()) {
            if (metric.getMetricName().equals(metricName)) {
                return metric;
            }
        }
        return null;
    }
}
