package com.nari.cap.trigger.http;

import com.nari.cap.domain.prometheus.model.valobj.MetricsResultVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusQueryVO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusRangeQueryVO;
import com.nari.cap.domain.prometheus.service.PrometheusService;
import com.nari.cap.types.common.Response;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/api/v1/prometheus")
public class PrometheusController {

    @Resource
    private PrometheusService prometheusService;

    @PostMapping("/instant")
    public Response<MetricsResultVO> instantQuery(@RequestBody PrometheusQueryVO request) {
        MetricsResultVO metricsResultVO = prometheusService.instantQuery(request.getMetricName(), request.getRegionCode(), request.getTime());
        return Response.success(metricsResultVO);
    }


    @PostMapping("/range")
    public Response<List<MetricsResultVO>> range(@RequestBody PrometheusRangeQueryVO request) {
        List<MetricsResultVO> metricsResultVOList = prometheusService.rangeQuery(request.getMetricName(),request.getRegionCode(),request.getStart(),request.getEnd(),request.getStep(), request.getStepUnit());
        return Response.success(metricsResultVOList);
    }
}
