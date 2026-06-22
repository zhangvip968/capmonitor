package com.nari.cap.domain.capacity.model.valobj;

import lombok.Data;

import java.util.List;

@Data
public class CapacityQueryVO {
    private String [] timeRange;
    private String provinceId;// 省份ID

    /**
     * 数据来源集合
     */
    private List<String> dataSourceCodes;
}
