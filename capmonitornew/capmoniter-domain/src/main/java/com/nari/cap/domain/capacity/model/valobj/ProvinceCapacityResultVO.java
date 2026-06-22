package com.nari.cap.domain.capacity.model.valobj;

import lombok.Data;

import java.util.List;

@Data
public class ProvinceCapacityResultVO {
    //网省名称
    private String provinceName;
    //已分配算力
    private String capacityValue;

    /**
     * 数据来源集合
     */
    private List<String> dataSourceCodes;

}
