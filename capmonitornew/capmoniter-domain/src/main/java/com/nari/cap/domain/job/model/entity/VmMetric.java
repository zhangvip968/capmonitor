package com.nari.cap.domain.job.model.entity;

import lombok.Data;

import java.util.Map;

@Data
public class VmMetric {
    // 指标名（如 computing_power_total）
    private String name;
    // 标签（如 province="1"）
    private Map<String, String> labels;
    // 指标值
    private double value;
    // 时间戳（毫秒）
    private long timestamp;
}
