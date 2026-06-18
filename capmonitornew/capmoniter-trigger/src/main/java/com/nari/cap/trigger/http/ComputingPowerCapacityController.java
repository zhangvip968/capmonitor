package com.nari.cap.trigger.http;


import com.nari.cap.domain.capacity.model.valobj.CapacityQueryVO;
import com.nari.cap.domain.capacity.model.valobj.CapacityRatioResultVO;
import com.nari.cap.domain.capacity.model.valobj.CapacityResultVO;
import com.nari.cap.domain.capacity.model.valobj.ResourcePoolMetricsResultVO;
import com.nari.cap.domain.capacity.model.valobj.ResourcePoolStatsResultVO;
import com.nari.cap.domain.capacity.service.ComputingPowerCapacityService;
import com.nari.cap.types.common.Response;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/cap/api/v1/capacity")
public class ComputingPowerCapacityController {


    @Resource
    private ComputingPowerCapacityService computingPowerCapacityService;


    @PostMapping("/overallStatistics")
    public Response<CapacityResultVO> overallStatistics(@RequestBody CapacityQueryVO capacityQueryVO) {
//        computing_power_total	算力容量（PFLOPS）
//        computing_power_allocated_total	已分配算力容量（PFLOPS）
//        server_total	服务器总数
//        ai_card_total	加速卡总数

        return Response.success(computingPowerCapacityService.overallStatistics(capacityQueryVO));
    }

    @PostMapping("/getBrandCapacityRatio")
    public Response<List<CapacityRatioResultVO>> getBrandCapacityRatio(@RequestBody CapacityQueryVO capacityQueryVO) {
        return Response.success(computingPowerCapacityService.getBrandCapacityRatio(capacityQueryVO));
    }

    @PostMapping("/queryAllProvinceCapacity")
    public Response<List<CapacityResultVO>> queryAllProvinceCapacity(@RequestBody CapacityQueryVO capacityQueryVO) {
//        computing_power_total	算力容量（PFLOPS）
//        computing_power_allocated_total	已分配算力容量（PFLOPS）
//        server_total	服务器总数
//        ai_card_total	加速卡总数

        return Response.success(computingPowerCapacityService.queryAllProvinceCapacity(capacityQueryVO));
    }

    @PostMapping("/getComputingResourcePoolMetrics")
    public Response<List<ResourcePoolMetricsResultVO>> getComputingResourcePoolMetrics(@RequestBody CapacityQueryVO capacityQueryVO) {
        return Response.success(computingPowerCapacityService.getComputingResourcePoolMetrics(capacityQueryVO));
    }



    @PostMapping("/getResourcePoolStatsOverview")
    public Response<List<ResourcePoolMetricsResultVO>> getResourcePoolStatsOverview(CapacityQueryVO capacityQueryVO) {
        return Response.success(computingPowerCapacityService.getResourcePoolStatsOverview(capacityQueryVO));
    }

}
