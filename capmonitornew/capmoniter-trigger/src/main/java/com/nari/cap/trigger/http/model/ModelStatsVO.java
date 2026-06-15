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
@Schema(description = "模型运营统计响应VO")
public class ModelStatsVO {

    @Schema(description = "模型数量(个)")
    private Integer modelCount;

    @Schema(description = "模型分类数量")
    private Integer modelCategoryCount;

    @Schema(description = "调用总量(万次)")
    private Long totalInvocationsActual;

    @Schema(description = "调用总量(万次)")
    private BigDecimal totalInvocations;

    @Schema(description = "调用总量较上周变化率(%)")
    private BigDecimal invocationWeekOverWeek;

    @Schema(description = "Token总量(亿)")
    private BigDecimal totalTokens;

    @Schema(description = "输入Token量(亿)")
    private BigDecimal inputTokens;

    @Schema(description = "输入Token占比(%)")
    private BigDecimal inputTokensRatio;

    @Schema(description = "输出Token量(亿)")
    private BigDecimal outputTokens;

    @Schema(description = "输出Token占比(%)")
    private BigDecimal outputTokensRatio;

    @Schema(description = "调用成功率(%)")
    private BigDecimal successRate;

    @Schema(description = "失败请求数(万次)")
    private BigDecimal failedRequests;
}