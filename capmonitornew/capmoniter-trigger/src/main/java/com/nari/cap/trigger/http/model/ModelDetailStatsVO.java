package com.nari.cap.trigger.http.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Schema(description = "模型详情统计响应VO")
public class ModelDetailStatsVO {

    @Schema(description = "模型名称")
    private String modelType;

    @Schema(description = "模型类型/分类")
    private String modelCategory;

    @Schema(description = "模型并发数")
    private BigDecimal modelConcurrency;

    @Schema(description = "调用次数(万次)")
    private BigDecimal totalInvocations;

    @Schema(description = "Token总量(亿)")
    private BigDecimal totalTokens;

    @Schema(description = "输入Token量(亿)")
    private BigDecimal inputTokens;

    @Schema(description = "输出Token量(亿)")
    private BigDecimal outputTokens;

    @Schema(description = "首Token延迟(毫秒)")
    private BigDecimal ttft;

    @Schema(description = "每输出Token耗时(毫秒/token)")
    private BigDecimal tpot;

    @Schema(description = "调用成功率(%)")
    private BigDecimal successRate;

    @Schema(description = "统计日期")
    private LocalDate statDate;
}