package com.nari.cap.domain.capacity.model.valobj;

import lombok.Data;

@Data
public class ResourcePoolMetricsResultVO {
    /**
     * 机型类型（如：ASCEND_910B）
     */
    private String modelType;

    /**
     * 厂商（如：HUAWEI / NVIDIA / ALIBABA / BAIDU）
     */
    private String vendor;

    /**
     * 显示名称（如：910B算力型号）
     */
    private String modelName;

    /**
     * 算力容量（单位：PFLOPS）
     */
    private Double capacityPflops;

    /**
     * 已分配算力（单位：PFLOPS）
     */
    private Double allocatedPflops;

    /**
     * 未分配算力（单位：PFLOPS）
     */
    private Double unallocatedPflops;

    /**
     * 算力利用率（0-1，如0.702表示70.2%）
     */
    private Double utilizationRate;

    /**
     * 服务器台数
     */
    private Integer serverCount;

    /**
     * 加速卡张数
     */
    private Integer cardCount;
}
