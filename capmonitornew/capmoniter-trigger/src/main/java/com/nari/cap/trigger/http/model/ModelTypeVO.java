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
@Schema(description = "模型下拉列表响应VO")
public class ModelTypeVO {

    @Schema(description = "模型类型")
    private String modelType;
}