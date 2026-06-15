package com.nari.cap.domain.prometheus.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 单条指标的区间采样数据（归属到某个省份下）
 * <p>
 * 与 {@link ProvinceMetricDataVO} 的区别：values/timestamps 是完整的时间序列数组，
 * 而非单个采样点。
 *
 * @see ProvinceRangeMetricsResultVO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvinceMetricRangeDataVO {

    /** 总部指标编码（替换 __name__），如 "HQ_CPU_USAGE" */
    private String hqMetricCode;

    /** 指标中文名称，如 "CPU使用率" */
    private String metricChnName;

    /** 指标单位，如 "%"、"MB" */
    private String unit;

    /** 所有采样值（按时间顺序） */
    private double[] values;

    /** 所有采样时间戳（毫秒，按时间顺序） */
    private long[] timestamps;

    /** 其余标签（已通过 labelNameMap 将key转换为中文名），已排除 __name__ 和省份标签 */
    private Map<String, Object> labels;
}
