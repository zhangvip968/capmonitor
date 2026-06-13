package com.nari.cap.domain.capacity.service;


import com.nari.cap.domain.capacity.model.valobj.CapacityQueryVO;
import com.nari.cap.domain.capacity.model.valobj.CapacityResultVO;
import com.nari.cap.domain.capacity.model.valobj.ProvinceCapacityResultVO;

import java.util.List;

public interface ComputingPowerCapacityService {
    CapacityResultVO overallStatistics(CapacityQueryVO capacityQueryVO);

    List<ProvinceCapacityResultVO> queryAllProvinceCapacity(CapacityQueryVO capacityQueryVO);
}
