package com.nari.cap.domain.capacity.model.valobj;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 单条指标明细（四图表共用数据源）
 */
@Data
public class TrendMetricVO {

    // 维度标识
    private String dataSourceCode; // 数据来源维度

    // ========== 左上：算力容量排名指标 ==========
    private BigDecimal computeCapacity; // 算力容量(PFLOPS)
    private Integer serverNum; // 服务器台数
    private Integer capacityRank; // 算力容量全国排名

    // ========== 右上：算力&显存利用率指标 ==========
    private BigDecimal avgComputeUtil; // 算力平均利用率(%)
    private BigDecimal avgMemUtil; // 显存平均利用率(%)
    private Integer utilRank; // 利用率维度排名

    // ========== 左下：模型调用指标 ==========
    private Long modelCallTimes; // 模型调用总次数
    private Integer modelInstanceNum; // 模型实例数量
    private Integer callRank; // 模型调用量排名

    // ========== 右下：Token业务指标 ==========
    private BigDecimal totalToken; // Token总量(亿)
    private Integer businessAppNum; // 业务应用数量
    private Integer tokenRank; // Token总量排名
}
