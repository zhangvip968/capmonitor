package com.nari.cap.infrastructure.adapter.repository.capacity;

import com.nari.cap.domain.capacity.model.valobj.CapacityQueryVO;
import com.nari.cap.domain.capacity.model.valobj.CapacityRatioResultVO;
import com.nari.cap.domain.capacity.model.valobj.CapacityResultVO;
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

        double unallocatedComputingPowerValue = computingPowerTotalValue - allocatedComputingPowerValue;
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
        String region = capacityQueryVO.getProvinceId();
        Map<String, String> variables = new HashMap<>();
        if (!DashboardConstant.ALL_PROVINCE.equals(capacityQueryVO.getProvinceId())) {
            variables.put("province", capacityQueryVO.getProvinceId());
            region = DashboardConstant.CITY;
        }

        List<ProvinceMetricsQueryVO> queryVOList = new ArrayList<>();
        ProvinceMetricsQueryVO computingPowerTotal = new ProvinceMetricsQueryVO();
        computingPowerTotal.setVariables(variables);
        computingPowerTotal.setMetricName(MonitorMetricConst.COMPUTING_POWER_TOTAL);
        queryVOList.add(computingPowerTotal);

        Map<String, PrometheusResultVO> metricResultMap = prometheusService.queryMetricsByMetricName(queryVOList, region, queryTime);
        Map<String, Double> brandCapacityMap = sumMetricLatestValueByLabel(metricResultMap,
                MonitorMetricConst.COMPUTING_POWER_TOTAL, "chip_type");
        double totalCapacity = 0D;
        for (Double capacityValue : brandCapacityMap.values()) {
            totalCapacity += capacityValue == null ? 0D : capacityValue;
        }

        List<CapacityRatioResultVO> resultVOList = new ArrayList<>();
        for (Map.Entry<String, Double> entry : brandCapacityMap.entrySet()) {
            double capacityValue = entry.getValue() == null ? 0D : entry.getValue();
            CapacityRatioResultVO resultVO = new CapacityRatioResultVO();
            resultVO.setBrandName(entry.getKey());
            resultVO.setCapacityValue(formatValue(capacityValue));
            resultVO.setCapacityRate(formatRate(calculateRate(capacityValue, totalCapacity)));
            resultVOList.add(resultVO);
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
            double unallocatedComputingPowerValue = computingPowerTotalValue - allocatedComputingPowerValue;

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
            result.put(provinceCode, (currentValue == null ? 0D : currentValue) + extractLatestValue(resultItem));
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
            result.put(labelValue, (currentValue == null ? 0D : currentValue) + extractLatestValue(resultItem));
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
        return value == null ? 0D : value;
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
            total += extractLatestValue(resultItem);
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
        return part / total * 100D;
    }

    private String formatValue(double value) {
        return BigDecimal.valueOf(value)
                .stripTrailingZeros()
                .toPlainString();
    }

    private String formatRate(double value) {
        return BigDecimal.valueOf(value)
                .setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
    }
}
