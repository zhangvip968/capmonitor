package com.nari.cap.domain.operationCenter.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 省市排名VO
 * <p>
 * 用于全网页面二级单位算力利用率柱状图，
 * 包含省份编码、名称、利用率和排名。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvinceRankingVO {

    /** 省份编码，如 "110000" */
    private String provinceCode;

    /** 省份名称，如 "北京市" */
    private String provinceName;

    /** 算力平均利用率 */
    private Double value;

    /** 排名，按利用率降序 */
    private Integer rank;
}
