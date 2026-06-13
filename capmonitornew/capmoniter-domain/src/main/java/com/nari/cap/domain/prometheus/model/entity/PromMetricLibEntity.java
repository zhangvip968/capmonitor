package com.nari.cap.domain.prometheus.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Prometheus指标库实体
 * <p>
 * 对应数据库表 prom_metric_lib，存储Prometheus指标的配置信息。
 * 每条记录定义了一个Prometheus指标的查询规则（promql）和元数据，
 * 用于指标名称替换和标签名称映射等数据转换场景。
 * <p>
 * 核心数据流：
 * <pre>
 *   prom_metric_lib表 → PromMetricLibPO → PromMetricLibEntity → PrometheusService（查询+转换+推送）
 * </pre>
 * <p>
 * 关键字段说明：
 * <ul>
 *   <li>{@link #promql} - 用于查询Prometheus的PromQL语句</li>
 *   <li>{@link #hqMetricCode} - 总部指标编码，查询结果中替换 __name__ 标签的值</li>
 *   <li>{@link #labelNameMap} - 标签名称映射，将Prometheus原始标签key替换为中文显示名</li>
 * </ul>
 *
 * @see com.nari.cap.domain.prometheus.service.PrometheusService#queryWithMetricTransform
 * @see com.nari.cap.domain.prometheus.service.PrometheusService#pushMetricToVictoriaMetrics
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromMetricLibEntity {

    /** 主键ID */
    private Long id;

    /** 网省编码，"all"表示全网，其他为省公司编码，如"110000"表示北京市 */
    private String region;

    /** 指标英文名称，对应Prometheus中的metric name，如 container_memory_swap */
    private String metricName;

    /** 指标中文名称，如"容器内存交换量"，用于前端展示 */
    private String metricChnName;

    /** prometheus查询语句（PromQL），如 sum(container_memory_swap)，用于实际查询Prometheus数据 */
    private String promql;

    /** 单位，如 %、ms、MB 等，用于前端展示 */
    private String unit;

    /** 指标类型，如 gauge（瞬时值）、counter（计数器）、histogram（直方图）等 */
    private String metricType;

    /** 业务域，指标所属的业务分类，如 cpu、memory、network 等 */
    private String businessDomain;

    /** 级别，如 province（省级）、city（市级），标识指标的行政级别 */
    private String level;

    /** 默认标签，JSONB格式，如 {"namespace":"default"}，指标预设的标签键值对 */
    private Map<String, String> labels;

    /**
     * 标签名称映射，JSONB格式
     * <p>
     * 用于将Prometheus返回的原始标签key替换为中文显示名。
     * key为原始标签名（如"instance"），value为中文显示名（如"实例"）。
     * <p>
     * 示例：{"instance":"实例","job":"任务","namespace":"命名空间"}
     * <p>
     * 转换效果：Prometheus返回 {"instance":"10.0.0.1:8080","job":"k8s"}
     *          → 转换后   {"实例":"10.0.0.1:8080","任务":"k8s"}
     */
    private Map<String, String> labelNameMap;

    /** 状态标识：1-启用，0-禁用。仅启用状态的指标才会被查询和推送 */
    private Integer status;

    /**
     * 总部指标编码
     * <p>
     * 用于替换Prometheus查询结果中 __name__ 标签的值。
     * 当此字段非空时，查询结果中的 __name__ 将被替换为该编码值；
     * 当此字段为空时，保留Prometheus原始的 __name__ 值。
     * <p>
     * 示例：原 __name__="container_memory_swap"，hqMetricCode="HQ_MEM_SWAP"
     *      → 替换后 __name__="HQ_MEM_SWAP"
     */
    private String hqMetricCode;

    private Map<String, String> variables;

    /**
     * 控制参数（非持久化），从 variables 中以 _ 前缀的 key 剥离而来。
     * <p>
     * 当前支持的控制参数：
     * <ul>
     *   <li>{@code _aggregate=sum} — 将所有省份的值求和，返回单条总计结果</li>
     * </ul>
     * 前端在 variables 中传 {@code "_aggregate": "sum"} 即可，不影响 PromQL 解析。
     */
    private transient Map<String, String> controlParams;
}
