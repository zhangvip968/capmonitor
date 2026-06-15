package com.nari.cap.domain.prometheus.adapter.repository;

import com.nari.cap.domain.prometheus.model.valobj.PrometheusQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusRangeQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;

public interface IPrometheusRepository {

    PrometheusResultVO query(PrometheusQueryVO queryVO);

    PrometheusResultVO queryRange(PrometheusRangeQueryVO rangeQueryVO);

    PrometheusResultVO queryVictoriaMetrics(PrometheusQueryVO queryVO);

    PrometheusResultVO queryRangeVictoriaMetrics(PrometheusRangeQueryVO rangeQueryVO);

}
