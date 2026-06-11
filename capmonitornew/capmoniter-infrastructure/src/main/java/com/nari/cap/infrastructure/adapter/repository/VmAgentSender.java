package com.nari.cap.infrastructure.adapter.repository;
import com.nari.cap.domain.job.model.entity.VmMetric;
import com.nari.cap.domain.prometheus.adapter.repository.IVmAgentSender;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.web.reactive.function.client.WebClient;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
public class VmAgentSender implements IVmAgentSender {

    @Value("${vmagent.push.url}")
    private String vmPushUrl;

    private final WebClient webClient;

    public VmAgentSender() {
        this.webClient = WebClient.create();
    }

    /** 批量推送指标 */
    @Override
    public void batchPush(List<VmMetric> metricList) {
        if (CollectionUtils.isEmpty(metricList)) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        metricList.forEach(metric -> sb.append(buildLineProtocol(metric)).append("\n"));
        String payload = sb.toString();

        webClient.post()
                .uri(vmPushUrl)
                .bodyValue(payload)
                .retrieve()
                .bodyToMono(Void.class)
                .doOnSuccess(v -> log.info("推送 {} 条指标到 vmagent 成功", metricList.size()))
                .doOnError(e -> log.error("推送指标到 vmagent 异常", e))
                .subscribe();
    }

    /** 构建 Prometheus Line Protocol */
    private String buildLineProtocol(VmMetric metric) {
        StringBuilder line = new StringBuilder(metric.getMetricName());
        Map<String, String> labels = metric.getLabels();
        if (!CollectionUtils.isEmpty(labels)) {
            line.append("{");
            String labelStr = labels.entrySet().stream()
                    .map(e -> e.getKey() + "=\"" + e.getValue() + "\"")
                    .collect(Collectors.joining(","));
            line.append(labelStr).append("}");
        }
        line.append(" ").append(metric.getValue()).append(" ").append(metric.getTimestamp());
        return line.toString();
    }
}