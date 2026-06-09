package com.nari.cap.domain.prometheus.service;

import com.nari.cap.domain.prometheus.adapter.repository.IPrometheusRepository;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusRangeQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

@Service
public class PrometheusService {

    @Resource
    private IPrometheusRepository prometheusRepository;

    public PrometheusResultVO instantQuery(String query, String time) {
        PrometheusQueryVO queryVO = PrometheusQueryVO.builder()
                .query(query)
                .time(time)
                .build();
        return prometheusRepository.query(queryVO);
    }

    public PrometheusResultVO rangeQuery(String query, String start, String end, String step) {
        PrometheusRangeQueryVO rangeQueryVO = PrometheusRangeQueryVO.builder()
                .query(query)
                .start(start)
                .end(end)
                .step(step)
                .build();
        return prometheusRepository.queryRange(rangeQueryVO);
    }

}
