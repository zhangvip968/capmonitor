package com.nari.cap.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nari.cap.domain.metric.model.entity.PromMetricLib;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PromMetricLibMapper extends BaseMapper<PromMetricLib> {
}
