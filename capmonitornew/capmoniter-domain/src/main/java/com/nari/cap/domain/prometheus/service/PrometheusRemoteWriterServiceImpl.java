package com.nari.cap.domain.prometheus.service;

import com.nari.cap.domain.prometheus.PrometheusRemoteWriterService;
import com.nari.cap.domain.prometheus.model.proto.Remote;
import com.nari.cap.domain.prometheus.model.proto.Types;
import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;
import com.nari.cap.types.common.HttpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.xerial.snappy.Snappy;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Prometheus Remote Write 推送实现
 * <p>
 * 将 PrometheusResultVO 中的时序数据通过 Prometheus Remote Write 协议写入 Prometheus 实例。
 * 流程：构建 WriteRequest → Protobuf 序列化 → Snappy 压缩 → HTTP POST /api/v1/write
 * <p>
 * HTTP 层复用 {@link HttpUtil#postBinary}，避免重复实现连接管理、Basic Auth、重试等逻辑。
 *
 * @author: cq
 * @date: 2026/06/12 10:12:17
 * @version: 1.1
 */
@Slf4j
@Service
public class PrometheusRemoteWriterServiceImpl implements PrometheusRemoteWriterService {

    /** Remote Write 路径后缀 */
    private static final String REMOTE_WRITE_PATH = "/api/v1/write";

    /** 最大重试次数 */
    private static final int MAX_RETRY = 3;

    /**
     * 将 PrometheusResultVO 中的时序数据通过 Remote Write 协议推送到 Prometheus。
     *
     * @param metricName 指标名称，写入 __name__ 标签（如 computing_power_total）
     * @param resultVO   Prometheus 查询结果（每条 result 包含 metric/values/timestamps）
     * @param url        Prometheus 实例地址（如 http://host:9090），方法内部拼接 /api/v1/write
     */
    @Override
    public void remoteWrite(String metricName, PrometheusResultVO resultVO, String url) {
        if (resultVO == null || resultVO.getResult() == null || resultVO.getResult().isEmpty()) {
            log.warn("remoteWrite 跳过：resultVO 为空或无数据, metricName={}", metricName);
            return;
        }

        try {
            // 1. 构建 WriteRequest
            Remote.WriteRequest writeRequest = buildWriteRequest(metricName, resultVO);

            // 2. Protobuf 序列化 + Snappy 压缩
            byte[] compressed = Snappy.compress(writeRequest.toByteArray());

            // 3. 拼接 Remote Write URL（复用 HttpUtil.buildRequestUrl 处理尾斜杠）
            String remoteWriteUrl = HttpUtil.buildRequestUrl(url, REMOTE_WRITE_PATH, null);

            // 4. 构建 Remote Write 协议专用请求头
            Map<String, String> extraHeaders = new LinkedHashMap<>();
            extraHeaders.put("Content-Encoding", "snappy");
            extraHeaders.put("X-Prometheus-Remote-Write-Version", "0.1.0");

            // 5. 发送二进制 POST，带重试（复用 HttpUtil.postBinary，含连接管理、Basic Auth、重试）
            boolean success = HttpUtil.postBinary(remoteWriteUrl, compressed,
                    "application/x-protobuf", extraHeaders, null, null, MAX_RETRY);
            if (!success) {
                log.error("remoteWrite 推送失败，已重试 {} 次, metricName={}, url={}", MAX_RETRY, metricName, url);
            }

        } catch (Exception e) {
            log.error("remoteWrite 构建/压缩异常, metricName={}, url={}", metricName, url, e);
        }
    }

    // ===================== 私有方法 =====================

    /**
     * 根据 PrometheusResultVO 构建 WriteRequest（含 Label 和 Sample）。
     *
     * @param metricName 指标名称（__name__ 标签值）
     * @param resultVO   数据来源
     * @return 构建好的 WriteRequest
     */
    private Remote.WriteRequest buildWriteRequest(String metricName, PrometheusResultVO resultVO) throws Exception {
        Remote.WriteRequest.Builder requestBuilder = Remote.WriteRequest.newBuilder();
        List<Map<String, Object>> results = resultVO.getResult();

        for (Map<String, Object> item : results) {
            Types.TimeSeries.Builder tsBuilder = Types.TimeSeries.newBuilder();

            // 添加 __name__ 标签
            tsBuilder.addLabels(Types.Label.newBuilder()
                    .setName("__name__")
                    .setValue(metricName)
                    .build());

            // 从 metric map 中提取其他标签（跳过 __name__ 避免重复）
            Object metricObj = item.get("metric");
            if (metricObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> metricMap = (Map<String, Object>) metricObj;
                for (Map.Entry<String, Object> entry : metricMap.entrySet()) {
                    if (!"__name__".equals(entry.getKey()) && entry.getValue() != null) {
                        tsBuilder.addLabels(Types.Label.newBuilder()
                                .setName(entry.getKey())
                                .setValue(String.valueOf(entry.getValue()))
                                .build());
                    }
                }
            }

            // 提取 values 和 timestamps，逐点构建 Sample
            double[] values = (double[]) item.get("values");
            long[] timestamps = (long[]) item.get("timestamps");

            if (values != null && timestamps != null && values.length == timestamps.length) {
                for (int i = 0; i < values.length; i++) {
                    tsBuilder.addSamples(Types.Sample.newBuilder()
                            .setValue(values[i])
                            .setTimestamp(timestamps[i])
                            .build());
                }
            }

            requestBuilder.addTimeseries(tsBuilder.build());
        }

        return requestBuilder.build();
    }
}
