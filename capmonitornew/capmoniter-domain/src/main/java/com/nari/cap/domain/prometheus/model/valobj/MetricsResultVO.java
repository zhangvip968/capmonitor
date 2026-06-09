package com.nari.cap.domain.prometheus.model.valobj;

import lombok.Data;

@Data
public class MetricsResultVO {
    private String time;
    private String value;
    private String unit;
}
