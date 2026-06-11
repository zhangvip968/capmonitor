package com.nari.cap.infrastructure.dao.po;

import lombok.Data;

import java.util.Date;

/**
 * Prometheus指标库表 prom_metric_lib 对应的PO（持久化对象）
 * <p>
 * 与数据库表 prom_metric_lib 一一映射，用于MyBatis数据读写。
 * 注意：labels 和 labelNameMap 在数据库中为JSONB类型，此处存储为String，
 * 由 Repository 层负责将JSON字符串解析为Map。
 * <p>
 * 对应SQL建表语句参见：sql/20260609/20260609-hmj-pg.sql
 *
 * @see com.nari.cap.infrastructure.adapter.repository.PromMetricLibRepository#convertToEntity
 */
@Data
public class PromMetricLibPO {

    /** 主键ID，对应数据库 BIGSERIAL */
    private Long id;

    /** 网省编码，如 "all"表示全网，"110000"表示北京市 */
    private String region;

    /** 指标英文名称，如 container_memory_swap */
    private String metricName;

    /** 指标中文名称，如"容器内存交换量" */
    private String metricChnName;

    /** PromQL查询语句，如 sum(container_memory_swap) */
    private String promql;

    /** 单位，如 %、ms、MB */
    private String unit;

    /** 指标类型，如 gauge、counter、histogram */
    private String metricType;

    /** 业务域，如 cpu、memory、network */
    private String businessDomain;

    /** 级别，如 province、city */
    private String level;

    /** 默认标签，JSONB格式字符串，如 '{"namespace":"default"}'，需在Repository层解析为Map */
    private String labels;

    /** 标签名称映射，JSONB格式字符串，如 '{"instance":"实例","job":"任务"}'，需在Repository层解析为Map */
    private String labelNameMap;

    /** 状态：1-启用，0-禁用 */
    private Integer status;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

    /** 总部指标编码，用于替换 __name__ 标签 */
    private String hqMetricCode;
}
