package com.nari.cap.domain.capacity.model.valobj;

import lombok.Data;

@Data
public class CapacityRatioResultVO {
    private String brandName;
    private String computingPowerUtilization;
    private String brandRate;
    private String allocatedComputingPower;
    private String unallocatedComputingPower;

}
