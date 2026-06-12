package com.nari.cap.domain.prometheus.model.proto;

import com.google.protobuf.CodedOutputStream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Prometheus Remote Write 核心时序数据类型定义（手动实现 Protobuf wire format 序列化）。
 * <p>
 * 包含 Label、Sample、TimeSeries、MetricMetadata 四个消息结构，
 * 对应 Prometheus 官方 types.proto，用于 Remote Write 协议的数据序列化。
 * 直接使用 Protobuf CodedOutputStream 手动编码，无需 protoc 生成代码。
 * </p>
 */
public final class Types {

    private Types() {
    }

    // ===================== Label =====================

    /**
     * Label：时序标签键值对（如 __name__=cpu_usage, province=320000）。
     * 对应 proto field: name(1, string), value(2, string)
     */
    public static final class Label {

        private final String name;
        private final String value;

        private Label(String name, String value) {
            this.name = name;
            this.value = value;
        }

        public String getName() {
            return name;
        }

        public String getValue() {
            return value;
        }

        /**
         * 序列化为 Protobuf 字节数组
         */
        public byte[] toByteArray() throws IOException {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CodedOutputStream out = CodedOutputStream.newInstance(baos);
            if (name != null && !name.isEmpty()) {
                out.writeString(1, name);
            }
            if (value != null && !value.isEmpty()) {
                out.writeString(2, value);
            }
            out.flush();
            return baos.toByteArray();
        }

        public static Builder newBuilder() {
            return new Builder();
        }

        /** Label Builder */
        public static final class Builder {
            private String name = "";
            private String value = "";

            /** 设置标签名称 */
            public Builder setName(String name) {
                this.name = name;
                return this;
            }

            /** 设置标签值 */
            public Builder setValue(String value) {
                this.value = value;
                return this;
            }

            public Label build() {
                return new Label(name, value);
            }
        }
    }

    // ===================== Sample =====================

    /**
     * Sample：单个时间点的采样值（毫秒级时间戳 + 浮点数值）。
     * 对应 proto field: value(1, double), timestamp(2, int64)
     */
    public static final class Sample {

        private final double value;
        private final long timestamp;

        private Sample(double value, long timestamp) {
            this.value = value;
            this.timestamp = timestamp;
        }

        public double getValue() {
            return value;
        }

        /** 获取毫秒级 Unix 时间戳 */
        public long getTimestamp() {
            return timestamp;
        }

        /**
         * 序列化为 Protobuf 字节数组
         */
        public byte[] toByteArray() throws IOException {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CodedOutputStream out = CodedOutputStream.newInstance(baos);
            if (Double.doubleToRawLongBits(value) != 0) {
                out.writeDouble(1, value);
            }
            if (timestamp != 0L) {
                out.writeInt64(2, timestamp);
            }
            out.flush();
            return baos.toByteArray();
        }

        public static Builder newBuilder() {
            return new Builder();
        }

        /** Sample Builder */
        public static final class Builder {
            private double value = 0D;
            private long timestamp = 0L;

            /** 设置采样值 */
            public Builder setValue(double value) {
                this.value = value;
                return this;
            }

            /** 设置毫秒级时间戳 */
            public Builder setTimestamp(long timestamp) {
                this.timestamp = timestamp;
                return this;
            }

            public Sample build() {
                return new Sample(value, timestamp);
            }
        }
    }

    // ===================== TimeSeries =====================

    /**
     * TimeSeries：一条完整时序数据，包含标签集合和采样点列表。
     * 对应 proto field: labels(1, repeated Label), samples(2, repeated Sample)
     */
    public static final class TimeSeries {

        private final List<Label> labels;
        private final List<Sample> samples;

        private TimeSeries(List<Label> labels, List<Sample> samples) {
            this.labels = Collections.unmodifiableList(new ArrayList<>(labels));
            this.samples = Collections.unmodifiableList(new ArrayList<>(samples));
        }

        public List<Label> getLabelsList() {
            return labels;
        }

        public List<Sample> getSamplesList() {
            return samples;
        }

        /**
         * 序列化为 Protobuf 字节数组
         */
        public byte[] toByteArray() throws IOException {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CodedOutputStream out = CodedOutputStream.newInstance(baos);
            for (Label label : labels) {
                byte[] labelBytes = label.toByteArray();
                out.writeByteArray(1, labelBytes);
            }
            for (Sample sample : samples) {
                byte[] sampleBytes = sample.toByteArray();
                out.writeByteArray(2, sampleBytes);
            }
            out.flush();
            return baos.toByteArray();
        }

        public static Builder newBuilder() {
            return new Builder();
        }

        /** TimeSeries Builder */
        public static final class Builder {
            private final List<Label> labels = new ArrayList<>();
            private final List<Sample> samples = new ArrayList<>();

            /** 添加一个标签 */
            public Builder addLabels(Label label) {
                if (label != null) {
                    labels.add(label);
                }
                return this;
            }

            /** 批量添加标签 */
            public Builder addAllLabels(Iterable<? extends Label> values) {
                for (Label v : values) {
                    if (v != null) {
                        labels.add(v);
                    }
                }
                return this;
            }

            /** 添加一个采样点 */
            public Builder addSamples(Sample sample) {
                if (sample != null) {
                    samples.add(sample);
                }
                return this;
            }

            public TimeSeries build() {
                return new TimeSeries(labels, samples);
            }
        }
    }

    // ===================== MetricMetadata =====================

    /**
     * MetricMetadata：指标元数据，包含指标类型、族名称和帮助说明。
     * 对应 proto field: type(1, enum), metric_family_name(2, string), help(3, string)
     */
    public static final class MetricMetadata {

        /** 指标类型枚举（对应 types.proto MetricType） */
        public enum MetricType {
            UNKNOWN(0), COUNTER(1), GAUGE(2), HISTOGRAM(3), SUMMARY(4), INFO(5), STATESET(6);

            private final int number;

            MetricType(int number) {
                this.number = number;
            }

            public int getNumber() {
                return number;
            }
        }

        private final MetricType type;
        private final String metricFamilyName;
        private final String help;

        private MetricMetadata(MetricType type, String metricFamilyName, String help) {
            this.type = type;
            this.metricFamilyName = metricFamilyName;
            this.help = help;
        }

        public MetricType getType() {
            return type;
        }

        public String getMetricFamilyName() {
            return metricFamilyName;
        }

        public String getHelp() {
            return help;
        }

        /**
         * 序列化为 Protobuf 字节数组
         */
        public byte[] toByteArray() throws IOException {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            CodedOutputStream out = CodedOutputStream.newInstance(baos);
            if (type != null && type != MetricType.UNKNOWN) {
                out.writeEnum(1, type.getNumber());
            }
            if (metricFamilyName != null && !metricFamilyName.isEmpty()) {
                out.writeString(2, metricFamilyName);
            }
            if (help != null && !help.isEmpty()) {
                out.writeString(3, help);
            }
            out.flush();
            return baos.toByteArray();
        }

        public static Builder newBuilder() {
            return new Builder();
        }

        /** MetricMetadata Builder */
        public static final class Builder {
            private MetricType type = MetricType.UNKNOWN;
            private String metricFamilyName = "";
            private String help = "";

            /** 设置指标类型 */
            public Builder setType(MetricType type) {
                this.type = type;
                return this;
            }

            /** 设置指标族名称 */
            public Builder setMetricFamilyName(String name) {
                this.metricFamilyName = name;
                return this;
            }

            /** 设置帮助说明 */
            public Builder setHelp(String help) {
                this.help = help;
                return this;
            }

            public MetricMetadata build() {
                return new MetricMetadata(type, metricFamilyName, help);
            }
        }
    }
}
