package com.nari.cap.domain.prometheus.service;

import com.nari.cap.domain.metric.model.entity.PromMetricLib;
import com.nari.cap.domain.metric.service.PromMetricLibService;
import com.nari.cap.domain.prometheus.adapter.repository.IPrometheusRepository;
import com.nari.cap.domain.prometheus.model.valobj.MetricsResultVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusRangeQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;
import com.nari.cap.types.common.DashboardConstant;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class PrometheusService {

    @Resource
    private IPrometheusRepository prometheusRepository;

    @Resource
    private PromMetricLibService promMetricLibService;

    public MetricsResultVO instantQuery(String metricName, String regionCode, String time) {
        PromMetricLib result = queryPromMetricLib(metricName, regionCode);
        if (result == null) {
            return null;
        }
        PrometheusQueryVO queryVO = PrometheusQueryVO.builder()
                .query(result.getPromql())
                .time(time)
                .build();
        PrometheusResultVO resultVO =  prometheusRepository.query(queryVO);
        if (resultVO == null || !DashboardConstant.SUCCESS.equals(resultVO.getStatus())) {
            return null;
        }
        return buildInstantResult(resultVO, result.getUnit());
    }

    public List<MetricsResultVO> rangeQuery(String metricName, String regionCode, String start, String end, String step, String unit) {
        PromMetricLib result = queryPromMetricLib(metricName, regionCode);
        if (result == null) {
            return Collections.emptyList();
        }
        PrometheusRangeQueryVO rangeQueryVO = PrometheusRangeQueryVO.builder()
                .query(result.getPromql())
                .start(start)
                .end(end)
                .step(step + unit)
                .build();
        PrometheusResultVO resultVO = prometheusRepository.queryRange(rangeQueryVO);
        if (resultVO == null || !DashboardConstant.SUCCESS.equals(resultVO.getStatus())) {
            return Collections.emptyList();
        }
        return buildRangeResult(resultVO, result.getUnit());
    }

    private PromMetricLib queryPromMetricLib(String metricName, String regionCode) {
        PromMetricLib query = new PromMetricLib();
        query.setStatus(DashboardConstant.ENABLE);
        query.setMetricName(metricName);
        query.setRegion(regionCode);
        return promMetricLibService.getOne(query);
    }

    private MetricsResultVO buildInstantResult(PrometheusResultVO resultVO, String unit) {
        if (resultVO.getResult() == null || resultVO.getResult().isEmpty()) {
            return null;
        }
        Object value = resultVO.getResult().get(0).get("value");
        List<?> pair = asList(value);
        if (pair.size() < 2) {
            return null;
        }
        MetricsResultVO metricsResultVO = new MetricsResultVO();
        metricsResultVO.setTime(String.valueOf(pair.get(0)));
        metricsResultVO.setValue(String.valueOf(pair.get(1)));
        metricsResultVO.setUnit(unit);
        return metricsResultVO;
    }

    private List<MetricsResultVO> buildRangeResult(PrometheusResultVO resultVO, String unit) {
        if (resultVO.getResult() == null || resultVO.getResult().isEmpty()) {
            return Collections.emptyList();
        }
        Object values = resultVO.getResult().get(0).get("values");
        List<?> valueList = asList(values);
        List<MetricsResultVO> results = new ArrayList<>(valueList.size());
        for (Object item : valueList) {
            List<?> pair = asList(item);
            if (pair.size() < 2) {
                continue;
            }
            MetricsResultVO metricsResultVO = new MetricsResultVO();
            metricsResultVO.setTime(String.valueOf(pair.get(0)));
            metricsResultVO.setValue(String.valueOf(pair.get(1)));
            metricsResultVO.setUnit(unit);
            results.add(metricsResultVO);
        }
        return results;
    }

    private List<?> asList(Object value) {
        if (value instanceof List) {
            return (List<?>) value;
        }
        return Collections.emptyList();
    }

}
