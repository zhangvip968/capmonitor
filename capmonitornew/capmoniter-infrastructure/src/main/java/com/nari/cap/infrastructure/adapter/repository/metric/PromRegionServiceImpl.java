package com.nari.cap.infrastructure.adapter.repository.metric;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.nari.cap.domain.metric.model.entity.PromRegion;
import com.nari.cap.domain.metric.service.PromRegionService;
import com.nari.cap.infrastructure.dao.PromRegionMapper;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PromRegionServiceImpl extends ServiceImpl<PromRegionMapper, PromRegion>
        implements PromRegionService {

    @Override
    public PromRegion getOne(PromRegion promRegion) {
        if (promRegion == null) {
            return null;
        }

        return lambdaQuery()
                .eq(promRegion.getId() != null, PromRegion::getId, promRegion.getId())
                .eq(StringUtils.isNotBlank(promRegion.getRegionCode()), PromRegion::getRegionCode, promRegion.getRegionCode())
                .eq(promRegion.getStatus() != null, PromRegion::getStatus, promRegion.getStatus())
                .last("LIMIT 1")
                .one();
    }

    @Override
    public List<PromRegion> getList(PromRegion promRegion) {
        if (promRegion == null) {
            return list();
        }

        return lambdaQuery()
                .eq(promRegion.getId() != null, PromRegion::getId, promRegion.getId())
                .eq(StringUtils.isNotBlank(promRegion.getRegionCode()), PromRegion::getRegionCode, promRegion.getRegionCode())
                .eq(StringUtils.isNotBlank(promRegion.getRegionName()), PromRegion::getRegionName, promRegion.getRegionName())
                .eq(StringUtils.isNotBlank(promRegion.getParentCode()), PromRegion::getParentCode, promRegion.getParentCode())
                .eq(promRegion.getLevel() != null, PromRegion::getLevel, promRegion.getLevel())
                .eq(promRegion.getSort() != null, PromRegion::getSort, promRegion.getSort())
                .eq(promRegion.getStatus() != null, PromRegion::getStatus, promRegion.getStatus())
                .eq(StringUtils.isNotBlank(promRegion.getRemark()), PromRegion::getRemark, promRegion.getRemark())
                .list();
    }


}
