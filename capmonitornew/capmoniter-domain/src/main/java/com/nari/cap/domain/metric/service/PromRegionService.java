package com.nari.cap.domain.metric.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.nari.cap.domain.metric.model.entity.PromRegion;

import java.util.List;

public interface PromRegionService extends IService<PromRegion> {
    PromRegion getOne(PromRegion promRegion);

    List<PromRegion> getList(PromRegion promRegion);
}
