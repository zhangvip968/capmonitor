package com.nari.cap.domain.prometheus.model.valobj;

import lombok.Data;

@Data
public class ModelInvocationDetailsVo {
    private String modelName;
    private String vramCapacity; // (GB)
    private String totalInvocations;// (Thousand Times)
    private String totalTokens;// (Billion)
    private String errorRateOfInvocations;
}
