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

    private String metricName;

    private String regionCode;

    private String start;

    private String end;

    private String step;

    /*
    *
    *
    *   s     = 秒
        m     = 分钟
        h     = 小时
        d     = 天
        w     = 周
        y     = 年
    * */
    private String stepUnit;

}