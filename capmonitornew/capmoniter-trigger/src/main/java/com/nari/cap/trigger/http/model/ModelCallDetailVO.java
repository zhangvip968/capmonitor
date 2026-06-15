package com.nari.cap.trigger.http.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "模型调用明细响应VO")
public class ModelCallDetailVO {

    @Schema(description = "模型类型")
    private String modelType;

    @Schema(description = "模型分类")
    private String modelCategory;

    @Schema(description = "调用次数")
    private Long totalInvocations;

    @Schema(description = "Token总量(亿)")
    private BigDecimal totalTokens;

    @Schema(description = "调用成功率(%)")
    private BigDecimal successRate;
}