package com.nari.cap.domain.capacity.model.valobj;

import lombok.Data;

@Data
public class ResourcePoolStatsResultVO {
    /**
     * 资源池ID/编码（如：ASCEND_910B_POOL_A）
     */
    private String poolId;

    /**
     * 资源池名称（如：910B池、P800池A）
     */
    private String poolName;

    /**
     * 对应机型类型（如：ASCEND_910B、NVIDIA_P800）
     */
    private String modelType;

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
     * 算力利用率（0-1，如0.75表示75.0%）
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
