package com.nari.cap.domain.capacity.service;


import com.nari.cap.domain.capacity.model.valobj.CapacityQueryVO;
import com.nari.cap.domain.capacity.model.valobj.CapacityResultVO;

public interface ComputingPowerCapacityService {
    CapacityResultVO overallStatistics(CapacityQueryVO capacityQueryVO);
}
