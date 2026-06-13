package com.nari.cap.domain.operationCenter.service.impl;

import com.nari.cap.domain.operationCenter.model.valobj.OverallStatVO;
import com.nari.cap.domain.operationCenter.model.valobj.ProvinceRankingVO;
import com.nari.cap.domain.operationCenter.model.valobj.TrendSeriesVO;
import com.nari.cap.domain.operationCenter.service.DashboardMockService;
import com.nari.cap.domain.prometheus.enums.ComputePowerMetricEnum;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 仪表盘 Mock 数据服务实现
 * <p>
 * 集中管理所有仪表盘降级模拟数据生成逻辑。
 * <p>
 * 启用方式：确保本类上的 @Service 未被注释。<br>
 * 禁用方式：注释掉本类上的 @Service 注解即可。
 */
@Service
public class DashboardMockServiceImpl implements DashboardMockService {

    @Override
    public double generateMockValue(ComputePowerMetricEnum metric) {
        switch (metric) {
            case CORE_RATE_AVG:
                return 60 + ThreadLocalRandom.current().nextDouble(10);
            case CORE_RATE_WORK_AVG:
                return 65 + ThreadLocalRandom.current().nextDouble(10);
            case CORE_RATE_NOT_WORK_AVG:
                return 50 + ThreadLocalRandom.current().nextDouble(10);
            case CORE_RATE_MAX_AVG:
                return 80 + ThreadLocalRandom.current().nextDouble(10);
            case MEMORY_AVG:
                return 55 + ThreadLocalRandom.current().nextDouble(15);
            default:
                return 60 + ThreadLocalRandom.current().nextDouble(20);
        }
    }

    @Override
    public String generateMockPeakTime() {
        int startHour = 13 + ThreadLocalRandom.current().nextInt(0, 3);
        int endHour = startHour + 2;
        return String.format("%02d:00-%02d:00", startHour, endHour);
    }

    @Override
    public List<Double> generateMockTrendValues(int size, ComputePowerMetricEnum metric) {
        List<Double> values = new ArrayList<>(size);
        double base = generateMockValue(metric);
        for (int i = 0; i < size; i++) {
            double v = base + ThreadLocalRandom.current().nextDouble(-8, 8);
            v = Math.max(30, Math.min(95, v));
            values.add(Math.round(v * 10) / 10.0);
        }
        return values;
    }

    @Override
    public List<ProvinceRankingVO> generateMockProvinceRanking() {
        List<ProvinceRankingVO> result = new ArrayList<>();
        String[] provinceCodes = {
                "110000", "120000", "130000", "140000", "150000", "210000", "220000",
                "230000", "310000", "320000", "330000", "340000", "350000", "360000",
                "370000", "410000", "420000", "430000", "440000", "450000",
                "460000", "500000", "510000", "520000", "530000", "540000", "610000",
                "620000", "630000", "640000", "650000", "710000",
                "810000", "820000"
        };
        String[] provinceNames = {
                "北京市", "天津市", "河北省", "山西省", "内蒙古自治区", "辽宁省", "吉林省",
                "黑龙江省", "上海市", "江苏省", "浙江省", "安徽省", "福建省", "江西省",
                "山东省", "河南省", "湖北省", "湖南省", "广东省", "广西壮族自治区",
                "海南省", "重庆市", "四川省", "贵州省", "云南省", "西藏自治区", "陕西省",
                "甘肃省", "青海省", "宁夏回族自治区", "新疆维吾尔自治区", "台湾省",
                "香港特别行政区", "澳门特别行政区"
        };
        List<ComputePowerMetricEnum> cpoMetrics = ComputePowerMetricEnum.getByMetricType("CPO");
        for (int i = 0; i < provinceCodes.length; i++) {
            // 为每个省份生成5个指标的模拟利用率
            Map<String, Double> metricsMap = new LinkedHashMap<>();
            for (ComputePowerMetricEnum metric : cpoMetrics) {
                double v = generateMockValue(metric) + ThreadLocalRandom.current().nextDouble(-5, 5);
                v = Math.max(20, Math.min(100, v));
                metricsMap.put(metric.getFieldKey(), Math.round(v * 10) / 10.0);
            }
            // 用 coreRateAvg 作为排序依据值
            double value = metricsMap.getOrDefault(ComputePowerMetricEnum.CORE_RATE_AVG.getFieldKey(), 0.0);
            result.add(ProvinceRankingVO.builder()
                    .provinceCode(provinceCodes[i])
                    .provinceName(provinceNames[i])
                    .value(value)
                    .metrics(metricsMap)
                    .build());
        }
        return result;
    }

    @Override
    public OverallStatVO generateMockOverallStat(ComputePowerMetricEnum metric) {
        double mockValue = generateMockValue(metric);
        double changeRate = ThreadLocalRandom.current().nextDouble(-10, 10);
        String peakTime = metric == ComputePowerMetricEnum.CORE_RATE_MAX_AVG
                ? generateMockPeakTime() : null;
        return OverallStatVO.builder()
                .metricName(metric.getMetricName())
                .metricChnName(metric.getMetricChnName())
                .value(Math.round(mockValue * 10) / 10.0)
                .unit(metric.getUnit())
                .changeRate(Math.round(changeRate * 10) / 10.0)
                .peakTime(peakTime)
                .build();
    }

    @Override
    public TrendSeriesVO generateMockTrendSeries(ComputePowerMetricEnum metric, int size) {
        List<Double> mockValues = generateMockTrendValues(size, metric);
        return TrendSeriesVO.builder()
                .metricName(metric.getMetricName())
                .metricChnName(metric.getMetricChnName())
                .values(mockValues)
                .build();
    }
}
