package com.nari.cap.domain.prometheus.model.valobj;

import lombok.Data;

import java.util.Map;

@Data
public class ProvinceMetricsQueryVO {

    private String metricName;

    private Map<String, String> variables;
}
