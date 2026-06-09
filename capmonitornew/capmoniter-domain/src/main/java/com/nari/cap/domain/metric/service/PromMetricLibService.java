package com.nari.cap.domain.metric.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.nari.cap.domain.metric.model.entity.PromMetricLib;

public interface PromMetricLibService extends IService<PromMetricLib> {
    PromMetricLib getOne(PromMetricLib  promMetricLib);
}
