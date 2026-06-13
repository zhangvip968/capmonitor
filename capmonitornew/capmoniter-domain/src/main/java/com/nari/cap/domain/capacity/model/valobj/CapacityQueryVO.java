package com.nari.cap.domain.capacity.model.valobj;

import lombok.Data;

@Data
public class CapacityQueryVO {
    private String [] timeRange;
    private String provinceId;// 省份ID
}
