package com.nari.cap.trigger.http.model;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.nari.cap.domain.prometheus.adapter.repository.IPromMetricLibRepository;
import com.nari.cap.domain.prometheus.enums.ComputePowerMetricEnum;
import com.nari.cap.domain.prometheus.model.entity.PromMetricLibEntity;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;
import com.nari.cap.domain.prometheus.service.PrometheusService;
import com.nari.cap.trigger.http.model.ModelDailyTrend;
import com.nari.cap.trigger.http.model.ModelDailyTrendMapper;
import com.nari.cap.trigger.http.model.IModelDailyTrendService;
import com.nari.cap.trigger.http.model.ModelStatsVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@Primary
@RequiredArgsConstructor
public class ModelDailyTrendServiceImpl
        extends ServiceImpl<ModelDailyTrendMapper, ModelDailyTrend>
        implements IModelDailyTrendService {

    private final ModelDailyTrendMapper modelDailyTrendMapper;

    @Resource
    private PrometheusService prometheusService;

    @Resource
    private IPromMetricLibRepository promMetricLibRepository;

    @Override
    public ModelStatsVO getModelStats(String provinceCode, LocalDate startDate, LocalDate endDate) {

//        List<String> metricNames = new ArrayList<>();
//        List<PromMetricLibEntity> entities = promMetricLibRepository.queryByRegionAndMetricNames(
//                null, metricNames);
//        Map<String, String> baseVariables = new HashMap<>();
//        if ((provinceCode != null && !provinceCode.isEmpty())) {
//            if (!"1".equals(provinceCode)) {
//                baseVariables.put("province", provinceCode);
//            }
//        }
//
//        // 使用已加载entity查询，不访问DB
//        for(PromMetricLibEntity entity:entities){
//            PrometheusResultVO vo = prometheusService.queryAndTransformEntity(
//                    entity, endDate.toString(), null, baseVariables, true);
//        }


        // 1. 获取当前周期统计数据
        ModelStatsVO stats = modelDailyTrendMapper.getModelStats(provinceCode, startDate, endDate);

        if (stats == null) {
            stats = ModelStatsVO.builder().build();
        }

        // 2. 计算上周同期的调用总量
        LocalDate lastWeekStart = startDate.minusDays(7);
        LocalDate lastWeekEnd = endDate.minusDays(7);

        Long lastWeekTotal = modelDailyTrendMapper.getLastWeekTotalInvocations(
                provinceCode, lastWeekStart, lastWeekEnd);

        // 3. 计算较上周变化率
        Long currentTotal = stats.getTotalInvocationsActual();
        if (currentTotal != null && currentTotal > 0 && lastWeekTotal != null && lastWeekTotal > 0) {
            BigDecimal changeRate = BigDecimal.valueOf(
                    (currentTotal - lastWeekTotal) * 100.0 / lastWeekTotal
            ).setScale(1, RoundingMode.HALF_UP);
            stats.setInvocationWeekOverWeek(changeRate);
        } else if (currentTotal != null && currentTotal > 0 && (lastWeekTotal == null || lastWeekTotal == 0)) {
            stats.setInvocationWeekOverWeek(BigDecimal.valueOf(100));
        } else {
            stats.setInvocationWeekOverWeek(BigDecimal.ZERO);
        }

        // 4. 设置默认值
        setDefaultValues(stats);

        return stats;
    }

    private void setDefaultValues(ModelStatsVO stats) {
        if (stats.getModelCount() == null) stats.setModelCount(0);
        if (stats.getModelCategoryCount() == null) stats.setModelCategoryCount(0);
        if (stats.getTotalInvocationsActual() == null) stats.setTotalInvocationsActual(0L);
        if (stats.getTotalInvocations() == null) stats.setTotalInvocations(BigDecimal.ZERO);
        if (stats.getTotalTokens() == null) stats.setTotalTokens(BigDecimal.ZERO);
        if (stats.getInputTokens() == null) stats.setInputTokens(BigDecimal.ZERO);
        if (stats.getInputTokensRatio() == null) stats.setInputTokensRatio(BigDecimal.ZERO);
        if (stats.getOutputTokens() == null) stats.setOutputTokens(BigDecimal.ZERO);
        if (stats.getOutputTokensRatio() == null) stats.setOutputTokensRatio(BigDecimal.ZERO);
        if (stats.getSuccessRate() == null) stats.setSuccessRate(BigDecimal.ZERO);
        if (stats.getFailedRequests() == null) stats.setFailedRequests(BigDecimal.ZERO);
    }


    @Override
    public List<ModelDetailStatsVO> getModelDetailStats(String provinceCode, String modelType,
                                                        LocalDate startDate, LocalDate endDate) {
//        // 处理省份编码
//        String finalProvinceCode = (provinceCode == null || provinceCode.trim().isEmpty())
//                ? "1" : provinceCode;

        // 处理模型分类
        String finalModelType = (modelType == null || modelType.trim().isEmpty())
                ? null : modelType;

        return modelDailyTrendMapper.getModelDetailStats(provinceCode, finalModelType,
                startDate, endDate);
    }

    @Override
    public List<ProvinceTokenStatsVO> getProvinceTokenStats(LocalDate startDate, LocalDate endDate) {
        return modelDailyTrendMapper.getProvinceTokenStats(startDate, endDate);
    }

    @Override
    public List<ModelCategoryTypeRatioVO> getModelCategoryTypeRatio(String provinceCode,
                                                                    LocalDate startDate,
                                                                    LocalDate endDate) {
        return modelDailyTrendMapper.getModelCategoryTypeRatio(provinceCode, startDate, endDate);
    }

    @Override
    public List<ModelCallDetailVO> getModelCallDetail(String provinceCode,
                                                      LocalDate startDate,
                                                      LocalDate endDate) {

        return modelDailyTrendMapper.getModelCallDetail(provinceCode, startDate, endDate);
    }

    @Override
    public List<ModelTypeVO> getModelTypeList(String provinceCode,
                                              LocalDate startDate,
                                              LocalDate endDate) {
        return modelDailyTrendMapper.getModelTypeList(provinceCode, startDate, endDate);
    }
}