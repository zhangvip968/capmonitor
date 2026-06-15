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
@Schema(description = "模型分类类型占比响应VO")
public class ModelCategoryTypeRatioVO {

    @Schema(description = "模型分类")
    private String modelCategory;

    @Schema(description = "模型类型数量（去重）")
    private Integer modelTypeCount;

    @Schema(description = "模型类型数量占比(%)")
    private Double modelTypePercentage;
}