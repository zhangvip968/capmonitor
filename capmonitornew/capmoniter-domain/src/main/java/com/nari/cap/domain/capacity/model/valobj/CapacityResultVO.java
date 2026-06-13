package com.nari.cap.domain.capacity.model.valobj;

import lombok.Data;

@Data
public class CapacityResultVO {
    private String provinceName;// 网省名称
    private String computingPowerNumber;// 算力服务器总数
    private String cardNumber; // 卡数
    private String computingPowerUtilization; // 算力容量
    private String allocatedComputingPower; // 已算力分配
    private String allocatedComputingPowerRate; // 已分配算力占比
    private String unallocatedComputingPower; // 未分配算力
    private String unallocatedComputingPowerRate;// 未分配算力占比

}
