package com.nari.cap.domain.prometheus.adapter.repository;

/**
 * VictoriaMetrics数据推送仓储接口
 * <p>
 * 定义向VictoriaMetrics推送时序数据的能力，由基础设施层
 * {@link com.nari.cap.infrastructure.adapter.repository.VictoriaMetricsRepository} 实现。
 * <p>
 * 数据推送遵循VictoriaMetrics的JSON行格式（JSONL），
 * 通过 /api/v1/import 端点进行数据导入。
 * <p>
 * JSON行格式示例（每行一个JSON对象，不可跨行换行）：
 * <pre>
 * {"metric":{"__name__":"HQ_MEM_SWAP","实例":"10.0.0.1:8080"},"values":[0,1.5],"timestamps":[1549891472010,1549891487724]}
 * </pre>
 *
 * @see <a href="https://docs.victoriametrics.com/victoriametrics/single-server-victoriametrics/#how-to-import-data-in-json-line-format">VictoriaMetrics JSON行格式文档</a>
 * @see com.nari.cap.infrastructure.adapter.repository.VictoriaMetricsRepository
 */
public interface IVictoriaMetricsRepository {

    /**
     * 推送JSON行格式数据到VictoriaMetrics
     * <p>
     * 将符合VictoriaMetrics JSON行格式的数据推送到 /api/v1/import 端点。
     * 每行数据包含一个时间序列的 metric（标签集）、values（采样值数组）、timestamps（时间戳数组）。
     * <p>
     * 注意：VictoriaMetrics要求每个JSON对象必须在一行内，不可包含换行符。
     *
     * @param jsonLines JSON行格式数据，多行数据以换行符(\n)分隔，每行一个完整JSON对象
     * @return true-推送成功（HTTP 2xx），false-推送失败
     */
    boolean pushJsonData(String jsonLines);
}
