package com.nari.cap.domain.prometheus.model.proto;

import com.google.protobuf.CodedOutputStream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Prometheus Remote Write 请求消息定义（对应 remote.proto）。
 * <p>
 * 包含 WriteRequest 消息结构，对应 Prometheus 官方 remote.proto，
 * 用于 Remote Write 协议的顶层请求体序列化。
 * 直接使用 Protobuf CodedOutputStream 手动编码，无需 protoc 生成代码。
 * </p>
 */
public final class Remote {

    private Remote() {
    }

    // ===================== WriteRequest =====================

    /**
     * WriteRequest：Prometheus Remote Write 顶层请求消息。
     * 对应 proto field: timeseries(1, repeated TimeSeries), metadata(3, repeated MetricMetadata)
     */
    public static final class WriteRequest {

        private final List<Types.TimeSeries> timeseries;
        private final List<Types.MetricMetadata> metadata;

        private WriteRequest(List<Types.TimeSeries> timeseries, List<Types.MetricMetadata> metadata) {
            this.timeseries = Collections.unmodifiableList(new ArrayList<>(timeseries));
            this.metadata = Collections.unmodifiableList(new ArrayList<>(metadata));
        }

        public List<Types.TimeSeries> getTimeseriesList() {
            return timeseries;
        }

        public List<Types.MetricMetadata> getMetadataList() {
            return metadata;
        }

        /**
         * 序列化为 Protobuf 字节数组，用于 Snappy 压缩后发送
         */
        public byte[] toByteArray() throws IOException {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CodedOutputStream out = CodedOutputStream.newInstance(baos);
            // field 1: repeated TimeSeries
            for (Types.TimeSeries ts : timeseries) {
                byte[] tsBytes = ts.toByteArray();
                out.writeByteArray(1, tsBytes);
            }
            // field 3: repeated MetricMetadata（注意：remote.proto 中 metadata 是 field 3）
            for (Types.MetricMetadata meta : metadata) {
                byte[] metaBytes = meta.toByteArray();
                out.writeByteArray(3, metaBytes);
            }
            out.flush();
            return baos.toByteArray();
        }

        public static Builder newBuilder() {
            return new Builder();
        }

        /** WriteRequest Builder */
        public static final class Builder {
            private final List<Types.TimeSeries> timeseries = new ArrayList<>();
            private final List<Types.MetricMetadata> metadata = new ArrayList<>();

            /** 添加一条时序数据 */
            public Builder addTimeseries(Types.TimeSeries ts) {
                if (ts != null) {
                    timeseries.add(ts);
                }
                return this;
            }

            /** 批量添加时序数据 */
            public Builder addAllTimeseries(Iterable<? extends Types.TimeSeries> values) {
                for (Types.TimeSeries ts : values) {
                    if (ts != null) {
                        timeseries.add(ts);
                    }
                }
                return this;
            }

            /** 添加指标元数据 */
            public Builder addMetadata(Types.MetricMetadata meta) {
                if (meta != null) {
                    metadata.add(meta);
                }
                return this;
            }

            public WriteRequest build() {
                return new WriteRequest(timeseries, metadata);
            }
        }
    }
}
