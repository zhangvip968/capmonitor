package com.nari.cap.domain.prometheus.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrometheusQueryVO {

    private String query;

    private String metricName;

    private String regionCode;

    private String time;

    private String step;

}