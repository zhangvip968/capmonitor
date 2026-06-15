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
@Schema(description = "省份Token统计响应VO")
public class ProvinceTokenStatsVO {

    @Schema(description = "省份编码")
    private String provinceCode;

    @Schema(description = "省份名称")
    private String provinceName;

    @Schema(description = "Token总量(亿)")
    private BigDecimal totalTokens;

    @Schema(description = "输入Token量(亿)")
    private BigDecimal inputTokens;

    @Schema(description = "输入Token占比(%)")
    private BigDecimal inputRatio;

    @Schema(description = "输出Token量(亿)")
    private BigDecimal outputTokens;

    @Schema(description = "输出Token占比(%)")
    private BigDecimal outputRatio;
}