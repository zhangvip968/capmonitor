package com.nari.cap.domain.metric.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("prom_metric_lib")
public class PromMetricLib {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String region;
    private String metricName;
    private String metricChnName;
    private String promql;
    private String unit;
    private String metricType;
    private String businessDomain;
    private String level;
    private String labels;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
