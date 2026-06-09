package com.nari.cap.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nari.cap.domain.metric.model.entity.PromRegion;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PromRegionMapper extends BaseMapper<PromRegion> {
}
