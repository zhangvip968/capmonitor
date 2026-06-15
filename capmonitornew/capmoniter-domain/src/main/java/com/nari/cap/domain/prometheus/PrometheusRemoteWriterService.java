package com.nari.cap.domain.prometheus;

import com.nari.cap.domain.prometheus.model.valobj.PrometheusResultVO;

/**
 * Prometheus Remote Write 服务接口。
 * <p>
 * 定义将时序数据通过 Prometheus Remote Write 协议写入 Prometheus 实例的能力。
 * 数据使用 Protobuf 序列化后经 Snappy 压缩，发送至 /api/v1/write 端点。
 * </p>
 */
public interface PrometheusRemoteWriterService {

    /**
     * 将 PrometheusResultVO 中的时序数据通过 Remote Write 协议推送到 Prometheus。
     * <p>
     * 内部流程：构建 WriteRequest（Label + Sample）→ Protobuf 序列化 → Snappy 压缩 → HTTP POST
     * </p>
     *
     * @param metricName 指标名称，写入 __name__ 标签（如 computing_power_total）
     * @param resultVO   Prometheus 查询结果数据（包含 metric 标签 map 和 values/timestamps 数组）
     * @param url        Prometheus 实例地址（如 http://host:9090），方法内部拼接 /api/v1/write
     */
    void remoteWrite(String metricName, PrometheusResultVO resultVO, String url);
}
