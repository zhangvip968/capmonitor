package com.nari.cap.trigger.http;

import com.nari.cap.api.dto.PrometheusQueryRequestDTO;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;
import com.nari.cap.domain.prometheus.service.PrometheusService;
import com.nari.cap.types.common.Response;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

@RestController
@RequestMapping("/api/v1/prometheus")
public class PrometheusController {

    @Resource
    private PrometheusService prometheusService;

    @PostMapping("/query")
    public Response<PrometheusResultVO> query(@RequestBody PrometheusQueryRequestDTO request) {
        PrometheusResultVO prometheusResultVO = prometheusService.instantQuery(request.getQuery(), request.getTime());
        return Response.success(prometheusResultVO);
    }
}
