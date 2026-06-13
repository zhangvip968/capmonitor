package com.nari.cap.trigger.http.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "模型分类占比响应VO")
public class ModelCategoryRatioVO {

    @Schema(description = "模型分类")
    private String modelCategory;

    @Schema(description = "调用次数")
    private Long categoryInvocations;

    @Schema(description = "占比(%)")
    private Double percentage;
}