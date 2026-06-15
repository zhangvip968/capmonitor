package com.nari.cap.domain.capacity.model.valobj;

import lombok.Data;

@Data
public class ResourcePoolMetricsResultVO {
    /**
     * 资源池名称
     */
    private String poolName;

    /**
     * 算力容量
     */
    private Double computingPowerCapacity;

    /**
     * 已分配算力
     */
    private Double allocatedComputingPower;

    /**
     * 已分配算力占比（百分比，如100表示100%）
     */
    private Double allocatedComputingPowerRate;

    /**
     * 未分配算力
     */
    private Double unallocatedComputingPower;

    /**
     * 未分配算力占比（百分比，如100表示100%）
     */
    private Double unallocatedComputingPowerRate;

    /**
     * 服务器台数
     */
    private Integer serverNumber;

    /**
     * 加速卡张数
     */
    private Integer cardNumber;
}
