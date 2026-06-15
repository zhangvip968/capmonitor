package com.nari.cap.infrastructure.adapter.repository.capacity;

import com.alibaba.fastjson.JSONArray;
import com.nari.cap.domain.capacity.model.valobj.CapacityQueryVO;
import com.nari.cap.domain.capacity.model.valobj.CapacityRatioResultVO;
import com.nari.cap.domain.capacity.model.valobj.CapacityResultVO;
import com.nari.cap.domain.capacity.model.valobj.ResourcePoolMetricsResultVO;
import com.nari.cap.domain.capacity.model.valobj.ResourcePoolStatsResultVO;
import com.nari.cap.domain.capacity.service.ComputingPowerCapacityService;
import com.nari.cap.domain.metric.model.entity.PromRegion;
import com.nari.cap.domain.metric.service.PromRegionService;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;
import com.nari.cap.domain.prometheus.model.valobj.ProvinceMetricsQueryVO;
import com.nari.cap.domain.prometheus.service.PrometheusService;
import com.nari.cap.types.common.DashboardConstant;
import com.nari.cap.types.common.MonitorMetricConst;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ComputingPowerCapacityServiceImpl implements ComputingPowerCapacityService {

    private static final int VALUE_SCALE = 6;
    private static final int RATE_SCALE = 2;

    @Resource
    PrometheusService prometheusService;

    @Resource
    PromRegionService promRegionService;

    @Override
    public CapacityResultVO overallStatistics(CapacityQueryVO capacityQueryVO) {
        CapacityResultVO capacityResultVO = new CapacityResultVO();
        String queryTime = capacityQueryVO.getTimeRange()[1];
        String region = capacityQueryVO.getProvinceId();
        Map<String, String> variables = new HashMap<>();
        if (!DashboardConstant.ALL_PROVINCE.equals(capacityQueryVO.getProvinceId())) {
            variables.put("province", capacityQueryVO.getProvinceId());
            region = DashboardConstant.CITY;
        }

        List<ProvinceMetricsQueryVO> queryVOList = new ArrayList<>();
        //查询 server_total	服务器总数
        ProvinceMetricsQueryVO serverTotal = new ProvinceMetricsQueryVO();

        serverTotal.setVariables(variables);
        serverTotal.setMetricName(MonitorMetricConst.SERVER_TOTAL);
        queryVOList.add(serverTotal);

        //查询ai_card_total	加速卡总数
        ProvinceMetricsQueryVO cardTotal = new ProvinceMetricsQueryVO();
        cardTotal.setVariables(variables);
        cardTotal.setMetricName(MonitorMetricConst.AI_CARD_TOTAL);
        queryVOList.add(cardTotal);

        //查询computing_power_total
        ProvinceMetricsQueryVO computingPowerTotal = new ProvinceMetricsQueryVO();
        computingPowerTotal.setVariables(variables);
        computingPowerTotal.setMetricName(MonitorMetricConst.COMPUTING_POWER_TOTAL);
        queryVOList.add(computingPowerTotal);

        //查询computing_power_allocated_total	已分配算力容量（PFLOPS）
        ProvinceMetricsQueryVO computingPowerAllocatedTotal = new ProvinceMetricsQueryVO();
        computingPowerAllocatedTotal.setVariables(variables);
        computingPowerAllocatedTotal.setMetricName(MonitorMetricConst.COMPUTING_POWER_ALLOCATED_TOTAL);
        queryVOList.add(computingPowerAllocatedTotal);

        Map<String, PrometheusResultVO> metricResultMap = prometheusService.queryMetricsByMetricName(queryVOList, region, queryTime);

        double serverTotalValue = sumMetricLatestValue(metricResultMap, MonitorMetricConst.SERVER_TOTAL);
        double cardTotalValue = sumMetricLatestValue(metricResultMap, MonitorMetricConst.AI_CARD_TOTAL);
        double computingPowerTotalValue = sumMetricLatestValue(metricResultMap, MonitorMetricConst.COMPUTING_POWER_TOTAL);
        double allocatedComputingPowerValue = sumMetricLatestValue(metricResultMap, MonitorMetricConst.COMPUTING_POWER_ALLOCATED_TOTAL);

        double unallocatedComputingPowerValue = subtractValue(computingPowerTotalValue, allocatedComputingPowerValue);
        double allocatedComputingPowerRate = calculateRate(allocatedComputingPowerValue, computingPowerTotalValue);
        double unallocatedComputingPowerRate = calculateRate(unallocatedComputingPowerValue, computingPowerTotalValue);

        capacityResultVO.setComputingPowerNumber(formatValue(serverTotalValue));
        capacityResultVO.setCardNumber(formatValue(cardTotalValue));
        capacityResultVO.setComputingPowerUtilization(formatValue(computingPowerTotalValue));
        capacityResultVO.setAllocatedComputingPower(formatValue(allocatedComputingPowerValue));
        capacityResultVO.setAllocatedComputingPowerRate(formatRate(allocatedComputingPowerRate));
        capacityResultVO.setUnallocatedComputingPower(formatValue(unallocatedComputingPowerValue));
        capacityResultVO.setUnallocatedComputingPowerRate(formatRate(unallocatedComputingPowerRate));

        return capacityResultVO;
    }

    public List<CapacityRatioResultVO> getBrandCapacityRatio(CapacityQueryVO capacityQueryVO) {
        //computing_power_total	算力容量（PFLOPS）	{province="1",chip_type="npu", chip_model="910B"}
        String queryTime = capacityQueryVO.getTimeRange()[1];
        String region = DashboardConstant.CITY;
        Map<String, String> variables = new HashMap<>();
        if (!DashboardConstant.ALL_PROVINCE.equals(capacityQueryVO.getProvinceId())) {
            variables.put("province", capacityQueryVO.getProvinceId());
        }

        List<ProvinceMetricsQueryVO> queryVOList = new ArrayList<>();
        ProvinceMetricsQueryVO computingPowerTotal = new ProvinceMetricsQueryVO();
        computingPowerTotal.setVariables(variables);
        computingPowerTotal.setMetricName(MonitorMetricConst.COMPUTING_POWER_TOTAL);
        queryVOList.add(computingPowerTotal);

        ProvinceMetricsQueryVO computingPowerAllocatedTotal = new ProvinceMetricsQueryVO();
        computingPowerAllocatedTotal.setVariables(variables);
        computingPowerAllocatedTotal.setMetricName(MonitorMetricConst.COMPUTING_POWER_ALLOCATED_TOTAL);
        queryVOList.add(computingPowerAllocatedTotal);

        Map<String, PrometheusResultVO> metricResultMap = prometheusService.queryMetricsByMetricName(queryVOList, region, queryTime);
        Map<String, Double> brandCapacityMap = sumMetricLatestValueByLabel(metricResultMap,
                MonitorMetricConst.COMPUTING_POWER_TOTAL, DashboardConstant.CHIP_TYPE_LABEL_NAME);
        Map<String, Double> brandAllocatedCapacityMap = sumMetricLatestValueByLabel(metricResultMap,
                MonitorMetricConst.COMPUTING_POWER_ALLOCATED_TOTAL, DashboardConstant.CHIP_TYPE_LABEL_NAME);
        double totalCapacity = 0D;
        for (Double capacityValue : brandCapacityMap.values()) {
            totalCapacity = addValue(totalCapacity, capacityValue == null ? 0D : capacityValue);
        }

        Set<String> brandNames = new LinkedHashSet<>();
        brandNames.addAll(brandCapacityMap.keySet());
        brandNames.addAll(brandAllocatedCapacityMap.keySet());

        List<CapacityRatioResultVO> resultVOList = new ArrayList<>();
        for (String brandName : brandNames) {
            double capacityValue = getMapValue(brandCapacityMap, brandName);
            double allocatedCapacityValue = getMapValue(brandAllocatedCapacityMap, brandName);
            double unallocatedCapacityValue = subtractValue(capacityValue, allocatedCapacityValue);

            CapacityRatioResultVO resultVO = new CapacityRatioResultVO();
            resultVO.setBrandName(brandName);
            resultVO.setComputingPowerUtilization(formatValue(capacityValue));
            resultVO.setBrandRate(formatRate(calculateRate(capacityValue, totalCapacity)));
            resultVO.setAllocatedComputingPower(formatValue(allocatedCapacityValue));
            resultVO.setUnallocatedComputingPower(formatValue(unallocatedCapacityValue));
            resultVOList.add(resultVO);
        }
        if (resultVOList.isEmpty()) {
            String result = "[\n" +
                    "    {\n" +
                    "      \"brandName\": \"昇腾\",\n" +
                    "      \"computingPowerUtilization\": \"944\",\n" +
                    "      \"brandRate\": \"35.12\",\n" +
                    "      \"allocatedComputingPower\": \"661\",\n" +
                    "      \"unallocatedComputingPower\": \"283\"\n" +
                    "    },\n" +
                    "    {\n" +
                    "      \"brandName\": \"昆仑芯\",\n" +
                    "      \"computingPowerUtilization\": \"612\",\n" +
                    "      \"brandRate\": \"22.77\",\n" +
                    "      \"allocatedComputingPower\": \"390\",\n" +
                    "      \"unallocatedComputingPower\": \"222\"\n" +
                    "    },\n" +
                    "    {\n" +
                    "      \"brandName\": \"英伟达\",\n" +
                    "      \"computingPowerUtilization\": \"842\",\n" +
                    "      \"brandRate\": \"31.32\",\n" +
                    "      \"allocatedComputingPower\": \"589\",\n" +
                    "      \"unallocatedComputingPower\": \"253\"\n" +
                    "    },\n" +
                    "    {\n" +
                    "      \"brandName\": \"平头哥\",\n" +
                    "      \"computingPowerUtilization\": \"290\",\n" +
                    "      \"brandRate\": \"10.79\",\n" +
                    "      \"allocatedComputingPower\": \"174\",\n" +
                    "      \"unallocatedComputingPower\": \"116\"\n" +
                    "    }\n" +
                    "  ]";
            resultVOList = JSONArray.parseArray(result, CapacityRatioResultVO.class);
        }
        return resultVOList;
    }


    public List<CapacityResultVO> queryAllProvinceCapacity(CapacityQueryVO capacityQueryVO) {
        String queryTime = capacityQueryVO.getTimeRange()[1];
        String region = DashboardConstant.CITY;
        List<ProvinceMetricsQueryVO> queryVOList = new ArrayList<>();
        //查询 server_total	服务器总数
        ProvinceMetricsQueryVO serverTotal = new ProvinceMetricsQueryVO();

        serverTotal.setMetricName(MonitorMetricConst.SERVER_TOTAL);
        queryVOList.add(serverTotal);

        //查询ai_card_total	加速卡总数
        ProvinceMetricsQueryVO cardTotal = new ProvinceMetricsQueryVO();
        cardTotal.setMetricName(MonitorMetricConst.AI_CARD_TOTAL);
        queryVOList.add(cardTotal);

        //查询computing_power_total
        ProvinceMetricsQueryVO computingPowerTotal = new ProvinceMetricsQueryVO();
        computingPowerTotal.setMetricName(MonitorMetricConst.COMPUTING_POWER_TOTAL);
        queryVOList.add(computingPowerTotal);

        //查询computing_power_allocated_total	已分配算力容量（PFLOPS）
        ProvinceMetricsQueryVO computingPowerAllocatedTotal = new ProvinceMetricsQueryVO();
        computingPowerAllocatedTotal.setMetricName(MonitorMetricConst.COMPUTING_POWER_ALLOCATED_TOTAL);
        queryVOList.add(computingPowerAllocatedTotal);

        Map<String, PrometheusResultVO> metricResultMap = prometheusService.queryMetricsByMetricName(queryVOList, region, queryTime);

        List<CapacityResultVO> capacityResultVOList = new ArrayList<>();
        Map<String, Double> serverTotalMap = sumMetricLatestValueByProvince(metricResultMap, MonitorMetricConst.SERVER_TOTAL);
        Map<String, Double> cardTotalMap = sumMetricLatestValueByProvince(metricResultMap, MonitorMetricConst.AI_CARD_TOTAL);
        Map<String, Double> computingPowerTotalMap = sumMetricLatestValueByProvince(metricResultMap, MonitorMetricConst.COMPUTING_POWER_TOTAL);
        Map<String, Double> allocatedComputingPowerMap = sumMetricLatestValueByProvince(metricResultMap, MonitorMetricConst.COMPUTING_POWER_ALLOCATED_TOTAL);

        Set<String> provinceCodes = new LinkedHashSet<>();
        provinceCodes.addAll(serverTotalMap.keySet());
        provinceCodes.addAll(cardTotalMap.keySet());
        provinceCodes.addAll(computingPowerTotalMap.keySet());
        provinceCodes.addAll(allocatedComputingPowerMap.keySet());

        Map<String, String> provinceNameMap = resolveProvinceNames(provinceCodes);
        for (String provinceCode : provinceCodes) {
            double serverTotalValue = getMapValue(serverTotalMap, provinceCode);
            double cardTotalValue = getMapValue(cardTotalMap, provinceCode);
            double computingPowerTotalValue = getMapValue(computingPowerTotalMap, provinceCode);
            double allocatedComputingPowerValue = getMapValue(allocatedComputingPowerMap, provinceCode);
            double unallocatedComputingPowerValue = subtractValue(computingPowerTotalValue, allocatedComputingPowerValue);

            CapacityResultVO capacityResultVO = new CapacityResultVO();
            capacityResultVO.setProvinceName(provinceNameMap.get(provinceCode));
            capacityResultVO.setComputingPowerNumber(formatValue(serverTotalValue));
            capacityResultVO.setCardNumber(formatValue(cardTotalValue));
            capacityResultVO.setComputingPowerUtilization(formatValue(computingPowerTotalValue));
            capacityResultVO.setAllocatedComputingPower(formatValue(allocatedComputingPowerValue));
            capacityResultVO.setAllocatedComputingPowerRate(formatRate(calculateRate(allocatedComputingPowerValue, computingPowerTotalValue)));
            capacityResultVO.setUnallocatedComputingPower(formatValue(unallocatedComputingPowerValue));
            capacityResultVO.setUnallocatedComputingPowerRate(formatRate(calculateRate(unallocatedComputingPowerValue, computingPowerTotalValue)));
            capacityResultVOList.add(capacityResultVO);
        }
        return capacityResultVOList;
    }


    public List<ResourcePoolMetricsResultVO> getComputingResourcePoolMetrics(CapacityQueryVO capacityQueryVO) {
        //computing_power_total	算力容量（PFLOPS）	{province="1",chip_type="npu", chip_model="910B"}
        //computing_power_allocated_total	已分配算力容量（PFLOPS）	{province="1",chip_type="npu", chip_model="910B"}
        //server_total	服务器总数	{province="320000",chip_type="npu", chip_model="910B",chip_type="npu",status="operational"}
        //ai_card_total	加速卡总数	{province="1",chip_model="910B",status="operational"}
        if (capacityQueryVO == null || capacityQueryVO.getTimeRange() == null || capacityQueryVO.getTimeRange().length < 2) {
            return new ArrayList<>();
        }

        String queryTime = capacityQueryVO.getTimeRange()[1];
        String region = DashboardConstant.CITY;
        Map<String, String> variables = new HashMap<>();
        String provinceId = capacityQueryVO.getProvinceId();
        if (provinceId != null && !DashboardConstant.ALL_PROVINCE.equals(provinceId)) {
            variables.put(DashboardConstant.PROVINCE_LABEL_NAME, provinceId);
        }

        List<ProvinceMetricsQueryVO> queryVOList = new ArrayList<>();
        ProvinceMetricsQueryVO computingPowerTotal = new ProvinceMetricsQueryVO();
        computingPowerTotal.setVariables(variables);
        computingPowerTotal.setMetricName(MonitorMetricConst.COMPUTING_POWER_TOTAL);
        queryVOList.add(computingPowerTotal);

        ProvinceMetricsQueryVO computingPowerAllocatedTotal = new ProvinceMetricsQueryVO();
        computingPowerAllocatedTotal.setVariables(variables);
        computingPowerAllocatedTotal.setMetricName(MonitorMetricConst.COMPUTING_POWER_ALLOCATED_TOTAL);
        queryVOList.add(computingPowerAllocatedTotal);

        ProvinceMetricsQueryVO serverTotal = new ProvinceMetricsQueryVO();
        serverTotal.setVariables(variables);
        serverTotal.setMetricName(MonitorMetricConst.SERVER_TOTAL);
        queryVOList.add(serverTotal);

        ProvinceMetricsQueryVO cardTotal = new ProvinceMetricsQueryVO();
        cardTotal.setVariables(variables);
        cardTotal.setMetricName(MonitorMetricConst.AI_CARD_TOTAL);
        queryVOList.add(cardTotal);

        Map<String, PrometheusResultVO> metricResultMap = prometheusService.queryMetricsByMetricName(queryVOList, region, queryTime);
        Map<String, Double> capacityMap = sumMetricLatestValueByLabel(metricResultMap,
                MonitorMetricConst.COMPUTING_POWER_TOTAL, DashboardConstant.CHIP_MODEL_LABEL_NAME);
        Map<String, Double> allocatedMap = sumMetricLatestValueByLabel(metricResultMap,
                MonitorMetricConst.COMPUTING_POWER_ALLOCATED_TOTAL, DashboardConstant.CHIP_MODEL_LABEL_NAME);
        Map<String, Double> serverMap = sumMetricLatestValueByLabel(metricResultMap,
                MonitorMetricConst.SERVER_TOTAL, DashboardConstant.CHIP_MODEL_LABEL_NAME);
        Map<String, Double> cardMap = sumMetricLatestValueByLabel(metricResultMap,
                MonitorMetricConst.AI_CARD_TOTAL, DashboardConstant.CHIP_MODEL_LABEL_NAME);

        Set<String> chipModels = new LinkedHashSet<>();
        chipModels.addAll(capacityMap.keySet());
        chipModels.addAll(allocatedMap.keySet());
        chipModels.addAll(serverMap.keySet());
        chipModels.addAll(cardMap.keySet());

        List<ResourcePoolMetricsResultVO> poolMetricsResultList = new ArrayList<>();
        for (String chipModel : chipModels) {
            double capacityPflops = getMapValue(capacityMap, chipModel);
            double allocatedPflops = getMapValue(allocatedMap, chipModel);
            double unallocatedPflops = subtractValue(capacityPflops, allocatedPflops);

            ResourcePoolMetricsResultVO resultVO = new ResourcePoolMetricsResultVO();
            resultVO.setModelType(chipModel);
            resultVO.setModelName(chipModel);
            resultVO.setCapacityPflops(normalizeMetricValue(capacityPflops));
            resultVO.setAllocatedPflops(normalizeMetricValue(allocatedPflops));
            resultVO.setUnallocatedPflops(normalizeMetricValue(unallocatedPflops));
            resultVO.setUtilizationRate(calculateRatio(allocatedPflops, capacityPflops));
            resultVO.setServerCount(toInteger(serverMap.get(chipModel)));
            resultVO.setCardCount(toInteger(cardMap.get(chipModel)));
            poolMetricsResultList.add(resultVO);
        }
        if (poolMetricsResultList.isEmpty()) {
            String result = "[\n" +
                    "  {\n" +
                    "    \"modelType\": \"ASCEND_910B\",\n" +
                    "    \"vendor\": \"HUAWEI\",\n" +
                    "    \"modelName\": \"910B算力型号\",\n" +
                    "    \"capacityPflops\": 624,\n" +
                    "    \"allocatedPflops\": 438,\n" +
                    "    \"unallocatedPflops\": 186,\n" +
                    "    \"utilizationRate\": 0.702,\n" +
                    "    \"serverCount\": 82,\n" +
                    "    \"cardCount\": 656\n" +
                    "  },\n" +
                    "  {\n" +
                    "    \"modelType\": \"ASCEND_910C\",\n" +
                    "    \"vendor\": \"HUAWEI\",\n" +
                    "    \"modelName\": \"910C算力型号\",\n" +
                    "    \"capacityPflops\": 518,\n" +
                    "    \"allocatedPflops\": 346,\n" +
                    "    \"unallocatedPflops\": 172,\n" +
                    "    \"utilizationRate\": 0.668,\n" +
                    "    \"serverCount\": 74,\n" +
                    "    \"cardCount\": 592\n" +
                    "  },\n" +
                    "  {\n" +
                    "    \"modelType\": \"NVIDIA_P800\",\n" +
                    "    \"vendor\": \"NVIDIA\",\n" +
                    "    \"modelName\": \"P800算力型号\",\n" +
                    "    \"capacityPflops\": 624,\n" +
                    "    \"allocatedPflops\": 438,\n" +
                    "    \"unallocatedPflops\": 186,\n" +
                    "    \"utilizationRate\": 0.702,\n" +
                    "    \"serverCount\": 624,\n" +
                    "    \"cardCount\": 624\n" +
                    "  },\n" +
                    "  {\n" +
                    "    \"modelType\": \"NVIDIA_GENERAL\",\n" +
                    "    \"vendor\": \"NVIDIA\",\n" +
                    "    \"modelName\": \"英伟达算力型号\",\n" +
                    "    \"capacityPflops\": 518,\n" +
                    "    \"allocatedPflops\": 346,\n" +
                    "    \"unallocatedPflops\": 172,\n" +
                    "    \"utilizationRate\": 0.668,\n" +
                    "    \"serverCount\": 74,\n" +
                    "    \"cardCount\": 592\n" +
                    "  },\n" +
                    "  {\n" +
                    "    \"modelType\": \"PPU_ALIBABA\",\n" +
                    "    \"vendor\": \"ALIBABA\",\n" +
                    "    \"modelName\": \"PPU算力型号\",\n" +
                    "    \"capacityPflops\": 624,\n" +
                    "    \"allocatedPflops\": 438,\n" +
                    "    \"unallocatedPflops\": 186,\n" +
                    "    \"utilizationRate\": 0.702,\n" +
                    "    \"serverCount\": 624,\n" +
                    "    \"cardCount\": 624\n" +
                    "  }\n" +
                    "]";
            poolMetricsResultList = JSONArray.parseArray(result, ResourcePoolMetricsResultVO.class);
        }
        return poolMetricsResultList;
    }

    public List<ResourcePoolStatsResultVO> getResourcePoolStatsOverview(CapacityQueryVO capacityQueryVO) {
        String result = "[\n" +
                "      {\n" +
                "        \"poolId\": \"ASCEND_910B_POOL_A\",\n" +
                "        \"poolName\": \"910B池\",\n" +
                "        \"modelType\": \"ASCEND_910B\",\n" +
                "        \"capacityPflops\": 96,\n" +
                "        \"allocatedPflops\": 72,\n" +
                "        \"unallocatedPflops\": 24,\n" +
                "        \"utilizationRate\": 0.750,\n" +
                "        \"serverCount\": 12,\n" +
                "        \"cardCount\": 96\n" +
                "      },\n" +
                "      {\n" +
                "        \"poolId\": \"ASCEND_910C_POOL_A\",\n" +
                "        \"poolName\": \"910C池\",\n" +
                "        \"modelType\": \"ASCEND_910C\",\n" +
                "        \"capacityPflops\": 86,\n" +
                "        \"allocatedPflops\": 62,\n" +
                "        \"unallocatedPflops\": 24,\n" +
                "        \"utilizationRate\": 0.721,\n" +
                "        \"serverCount\": 11,\n" +
                "        \"cardCount\": 88\n" +
                "      },\n" +
                "      {\n" +
                "        \"poolId\": \"NVIDIA_P800_POOL_A\",\n" +
                "        \"poolName\": \"P800池A\",\n" +
                "        \"modelType\": \"NVIDIA_P800\",\n" +
                "        \"capacityPflops\": 72,\n" +
                "        \"allocatedPflops\": 50,\n" +
                "        \"unallocatedPflops\": 22,\n" +
                "        \"utilizationRate\": 0.694,\n" +
                "        \"serverCount\": 10,\n" +
                "        \"cardCount\": 80\n" +
                "      },\n" +
                "      {\n" +
                "        \"poolId\": \"NVIDIA_GENERAL_POOL_A\",\n" +
                "        \"poolName\": \"英伟达池A\",\n" +
                "        \"modelType\": \"NVIDIA_GENERAL\",\n" +
                "        \"capacityPflops\": 124,\n" +
                "        \"allocatedPflops\": 95,\n" +
                "        \"unallocatedPflops\": 29,\n" +
                "        \"utilizationRate\": 0.766,\n" +
                "        \"serverCount\": 18,\n" +
                "        \"cardCount\": 144\n" +
                "      },\n" +
                "      {\n" +
                "        \"poolId\": \"PPU_POOL_A\",\n" +
                "        \"poolName\": \"PPU池A\",\n" +
                "        \"modelType\": \"PPU_ALIBABA\",\n" +
                "        \"capacityPflops\": 42,\n" +
                "        \"allocatedPflops\": 25,\n" +
                "        \"unallocatedPflops\": 17,\n" +
                "        \"utilizationRate\": 0.595,\n" +
                "        \"serverCount\": 11,\n" +
                "        \"cardCount\": 88\n" +
                "      },\n" +
                "      {\n" +
                "        \"poolId\": \"RESOURCE_POOL_A\",\n" +
                "        \"poolName\": \"资源池A\",\n" +
                "        \"modelType\": \"ASCEND_910B\",\n" +
                "        \"capacityPflops\": 96,\n" +
                "        \"allocatedPflops\": 72,\n" +
                "        \"unallocatedPflops\": 24,\n" +
                "        \"utilizationRate\": 0.750,\n" +
                "        \"serverCount\": 12,\n" +
                "        \"cardCount\": 96\n" +
                "      },\n" +
                "      {\n" +
                "        \"poolId\": \"RESOURCE_POOL_B\",\n" +
                "        \"poolName\": \"资源池B\",\n" +
                "        \"modelType\": \"ASCEND_910C\",\n" +
                "        \"capacityPflops\": 518,\n" +
                "        \"allocatedPflops\": 346,\n" +
                "        \"unallocatedPflops\": 172,\n" +
                "        \"utilizationRate\": 0.668,\n" +
                "        \"serverCount\": 74,\n" +
                "        \"cardCount\": 592\n" +
                "      },\n" +
                "      {\n" +
                "        \"poolId\": \"NVIDIA_P800_POOL_B\",\n" +
                "        \"poolName\": \"P800池B\",\n" +
                "        \"modelType\": \"NVIDIA_P800\",\n" +
                "        \"capacityPflops\": 72,\n" +
                "        \"allocatedPflops\": 50,\n" +
                "        \"unallocatedPflops\": 22,\n" +
                "        \"utilizationRate\": 0.694,\n" +
                "        \"serverCount\": 10,\n" +
                "        \"cardCount\": 80\n" +
                "      },\n" +
                "      {\n" +
                "        \"poolId\": \"NVIDIA_GENERAL_POOL_B\",\n" +
                "        \"poolName\": \"英伟达池B\",\n" +
                "        \"modelType\": \"NVIDIA_GENERAL\",\n" +
                "        \"capacityPflops\": 124,\n" +
                "        \"allocatedPflops\": 95,\n" +
                "        \"unallocatedPflops\": 29,\n" +
                "        \"utilizationRate\": 0.766,\n" +
                "        \"serverCount\": 18,\n" +
                "        \"cardCount\": 144\n" +
                "      },\n" +
                "      {\n" +
                "        \"poolId\": \"PPU_POOL_B\",\n" +
                "        \"poolName\": \"PPU池B\",\n" +
                "        \"modelType\": \"PPU_ALIBABA\",\n" +
                "        \"capacityPflops\": 42,\n" +
                "        \"allocatedPflops\": 25,\n" +
                "        \"unallocatedPflops\": 17,\n" +
                "        \"utilizationRate\": 0.595,\n" +
                "        \"serverCount\": 11,\n" +
                "        \"cardCount\": 88\n" +
                "      }\n" +
                "    ]";
        List<ResourcePoolStatsResultVO> resourcePoolStatsResultVOList = JSONArray.parseArray(result, ResourcePoolStatsResultVO.class);
        return resourcePoolStatsResultVOList;
    }

    private Map<String, Double> sumMetricLatestValueByProvince(Map<String, PrometheusResultVO> metricResultMap, String metricName) {
        Map<String, Double> result = new LinkedHashMap<>();
        if (metricResultMap == null || metricResultMap.isEmpty()) {
            return result;
        }
        PrometheusResultVO resultVO = metricResultMap.get(metricName);
        if (resultVO == null || resultVO.getResult() == null || resultVO.getResult().isEmpty()) {
            return result;
        }
        for (Map<String, Object> resultItem : resultVO.getResult()) {
            String provinceCode = extractProvinceCode(resultItem);
            if (provinceCode == null || provinceCode.isEmpty()) {
                continue;
            }
            Double currentValue = result.get(provinceCode);
            result.put(provinceCode, addValue(currentValue == null ? 0D : currentValue, extractLatestValue(resultItem)));
        }
        return result;
    }

    private Map<String, Double> sumMetricLatestValueByLabel(Map<String, PrometheusResultVO> metricResultMap,
                                                            String metricName, String labelName) {
        Map<String, Double> result = new LinkedHashMap<>();
        if (metricResultMap == null || metricResultMap.isEmpty()) {
            return result;
        }
        PrometheusResultVO resultVO = metricResultMap.get(metricName);
        if (resultVO == null || resultVO.getResult() == null || resultVO.getResult().isEmpty()) {
            return result;
        }
        for (Map<String, Object> resultItem : resultVO.getResult()) {
            String labelValue = extractMetricLabel(resultItem, labelName);
            if (labelValue == null || labelValue.isEmpty()) {
                continue;
            }
            Double currentValue = result.get(labelValue);
            result.put(labelValue, addValue(currentValue == null ? 0D : currentValue, extractLatestValue(resultItem)));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private String extractMetricLabel(Map<String, Object> resultItem, String labelName) {
        if (resultItem == null) {
            return null;
        }
        Object metricObj = resultItem.get("metric");
        if (!(metricObj instanceof Map)) {
            return null;
        }
        Map<String, Object> metric = (Map<String, Object>) metricObj;
        Object labelValue = metric.get(labelName);
        if (labelValue == null && "chip_type".equals(labelName)) {
            labelValue = metric.get("chipType");
        }
        return labelValue == null ? null : String.valueOf(labelValue);
    }

    @SuppressWarnings("unchecked")
    private String extractProvinceCode(Map<String, Object> resultItem) {
        if (resultItem == null) {
            return null;
        }
        Object metricObj = resultItem.get("metric");
        if (!(metricObj instanceof Map)) {
            return null;
        }
        Map<String, Object> metric = (Map<String, Object>) metricObj;
        Object provinceCode = metric.get("province");
        if (provinceCode == null) {
            provinceCode = metric.get("provinceCode");
        }
        if (provinceCode == null) {
            provinceCode = metric.get("region");
        }
        return provinceCode == null ? null : String.valueOf(provinceCode);
    }

    private Map<String, String> resolveProvinceNames(Set<String> provinceCodes) {
        Map<String, String> provinceNameMap = new HashMap<>();
        if (provinceCodes == null || provinceCodes.isEmpty()) {
            return provinceNameMap;
        }
        List<PromRegion> regions = promRegionService.lambdaQuery()
                .in(PromRegion::getRegionCode, provinceCodes)
                .eq(PromRegion::getStatus, DashboardConstant.ENABLE)
                .list();
        for (PromRegion region : regions) {
            if (region.getRegionName() != null) {
                provinceNameMap.put(region.getRegionCode(), region.getRegionName());
            }
        }
        for (String provinceCode : provinceCodes) {
            if (!provinceNameMap.containsKey(provinceCode)) {
                provinceNameMap.put(provinceCode, provinceCode);
            }
        }
        return provinceNameMap;
    }

    private double getMapValue(Map<String, Double> map, String key) {
        Double value = map.get(key);
        return value == null ? 0D : normalizeMetricValue(value);
    }

    private Integer toInteger(Double value) {
        if (value == null) {
            return 0;
        }
        return BigDecimal.valueOf(value)
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();
    }

    private double sumMetricLatestValue(Map<String, PrometheusResultVO> metricResultMap, String metricName) {
        if (metricResultMap == null || metricResultMap.isEmpty()) {
            return 0D;
        }
        PrometheusResultVO resultVO = metricResultMap.get(metricName);
        if (resultVO == null || resultVO.getResult() == null || resultVO.getResult().isEmpty()) {
            return 0D;
        }
        double total = 0D;
        for (Map<String, Object> resultItem : resultVO.getResult()) {
            total = addValue(total, extractLatestValue(resultItem));
        }
        return total;
    }

    private double extractLatestValue(Map<String, Object> resultItem) {
        if (resultItem == null || resultItem.isEmpty()) {
            return 0D;
        }
        Object valuesObj = resultItem.get("values");
        if (valuesObj instanceof double[]) {
            double[] values = (double[]) valuesObj;
            return values.length == 0 ? 0D : values[values.length - 1];
        }
        if (valuesObj instanceof List) {
            return extractLatestListValue((List<?>) valuesObj);
        }
        Object valueObj = resultItem.get("value");
        if (valueObj instanceof List) {
            List<?> valuePair = (List<?>) valueObj;
            return valuePair.size() < 2 ? 0D : parseDouble(valuePair.get(1));
        }
        return parseDouble(valueObj);
    }

    private double extractLatestListValue(List<?> values) {
        if (values.isEmpty()) {
            return 0D;
        }
        Object latestValue = values.get(values.size() - 1);
        if (latestValue instanceof List) {
            List<?> valuePair = (List<?>) latestValue;
            return valuePair.size() < 2 ? 0D : parseDouble(valuePair.get(1));
        }
        return parseDouble(latestValue);
    }

    private double parseDouble(Object value) {
        if (value == null) {
            return 0D;
        }
        if (value instanceof Number) {
            return normalizeDouble(((Number) value).doubleValue());
        }
        try {
            return normalizeDouble(Double.parseDouble(String.valueOf(value)));
        } catch (NumberFormatException e) {
            return 0D;
        }
    }

    private double normalizeDouble(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0D;
        }
        return value;
    }

    private double calculateRate(double part, double total) {
        if (total == 0D) {
            return 0D;
        }
        return toMetricDecimal(part)
                .multiply(BigDecimal.valueOf(100))
                .divide(toMetricDecimal(total), VALUE_SCALE, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private double calculateRatio(double part, double total) {
        if (total == 0D) {
            return 0D;
        }
        return toMetricDecimal(part)
                .divide(toMetricDecimal(total), VALUE_SCALE, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .doubleValue();
    }

    private double addValue(double left, double right) {
        return toMetricDecimal(left)
                .add(toMetricDecimal(right))
                .setScale(VALUE_SCALE, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .doubleValue();
    }

    private double subtractValue(double left, double right) {
        return toMetricDecimal(left)
                .subtract(toMetricDecimal(right))
                .setScale(VALUE_SCALE, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .doubleValue();
    }

    private double normalizeMetricValue(double value) {
        return toMetricDecimal(value)
                .stripTrailingZeros()
                .doubleValue();
    }

    private BigDecimal toMetricDecimal(double value) {
        return BigDecimal.valueOf(normalizeDouble(value))
                .setScale(VALUE_SCALE, RoundingMode.HALF_UP);
    }

    private String formatValue(double value) {
        return toMetricDecimal(value)
                .stripTrailingZeros()
                .toPlainString();
    }

    private String formatRate(double value) {
        return BigDecimal.valueOf(normalizeDouble(value))
                .setScale(RATE_SCALE, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }
}
