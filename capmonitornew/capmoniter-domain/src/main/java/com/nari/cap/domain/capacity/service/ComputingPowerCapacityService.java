package com.nari.cap.domain.capacity.service;


import com.nari.cap.domain.capacity.model.valobj.CapacityQueryVO;
import com.nari.cap.domain.capacity.model.valobj.CapacityRatioResultVO;
import com.nari.cap.domain.capacity.model.valobj.CapacityResultVO;
import com.nari.cap.domain.capacity.model.valobj.ResourcePoolMetricsResultVO;
import com.nari.cap.domain.capacity.model.valobj.ResourcePoolStatsResultVO;

import java.util.List;

public interface ComputingPowerCapacityService {
    CapacityResultVO overallStatistics(CapacityQueryVO capacityQueryVO);

    List<CapacityRatioResultVO> getBrandCapacityRatio(CapacityQueryVO capacityQueryVO);

    List<CapacityResultVO> queryAllProvinceCapacity(CapacityQueryVO capacityQueryVO);

    List<ResourcePoolMetricsResultVO> getComputingResourcePoolMetrics(CapacityQueryVO capacityQueryVO);

    List<ResourcePoolMetricsResultVO> getResourcePoolStatsOverview(CapacityQueryVO capacityQueryVO);
}
