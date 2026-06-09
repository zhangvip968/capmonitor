package com.nari.cap.domain.prometheus.model.valobj;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrometheusRangeQueryVO {

    private String query;

    private String start;

    private String end;

    private String step;

}