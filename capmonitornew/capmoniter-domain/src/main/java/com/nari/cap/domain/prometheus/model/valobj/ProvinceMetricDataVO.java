package com.nari.cap.domain.prometheus.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 单条指标数据（归属到某个省份下）
 * <p>
 * 包含转换后的指标编码、中文名、单位、数值、时间戳以及经过标签名替换后的其余标签。
 *
 * @see ProvinceMetricResultVO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvinceMetricDataVO {

    /** 总部指标编码（替换 __name__），如 "HQ_CPU_USAGE" */
    private String hqMetricCode;

    /** 指标中文名称，如 "CPU使用率" */
    private String metricChnName;

    /** 指标单位，如 "%"、"MB" */
    private String unit;

    /** 指标采样值 */
    private Double value;

    /** 采样时间戳（毫秒） */
    private Long timestamp;

    /** 其余标签（已通过 labelNameMap 将key转换为中文名），已排除 __name__ 和省份标签 */
    private Map<String, Object> labels;
}
