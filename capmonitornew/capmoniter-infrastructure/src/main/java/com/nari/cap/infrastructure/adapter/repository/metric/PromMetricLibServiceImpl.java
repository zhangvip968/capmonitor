package com.nari.cap.infrastructure.adapter.repository.metric;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.nari.cap.domain.metric.model.entity.PromMetricLib;
import com.nari.cap.domain.metric.service.PromMetricLibService;
import com.nari.cap.infrastructure.dao.PromMetricLibMapper;
import com.nari.cap.types.common.DashboardConstant;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Service
public class PromMetricLibServiceImpl extends ServiceImpl<PromMetricLibMapper, PromMetricLib>
        implements PromMetricLibService {
    @Override
    public PromMetricLib getOne(PromMetricLib promMetricLib) {
        if (promMetricLib == null) {
            return null;
        }
        promMetricLib.setStatus(DashboardConstant.ENABLE);
        return lambdaQuery()
                .eq(StringUtils.isNotBlank(promMetricLib.getRegion()), PromMetricLib::getRegion, promMetricLib.getRegion())
                .eq(promMetricLib.getStatus() != null, PromMetricLib::getStatus, promMetricLib.getStatus())
                .eq(StringUtils.isNotBlank(promMetricLib.getMetricName()), PromMetricLib::getMetricName, promMetricLib.getMetricName())
                .last("LIMIT 1")
                .one();
    }
}
