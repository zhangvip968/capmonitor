package com.nari.cap.trigger.http.model;

import com.nari.cap.trigger.http.model.IModelDailyTrendService;
import com.nari.cap.trigger.http.model.ModelStatsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/model-stats")
@Tag(name = "模型运行", description = "模型运营数据统计接口")
@RequiredArgsConstructor
public class ModelStatsController {

    private final IModelDailyTrendService modelDailyTrendService;

    @GetMapping("/summary")
    @Operation(summary = "总体统计")
    public ModelStatsVO getModelStats(
            @Parameter(description = "省份编码，不传则查全网")
            @RequestParam(required = false) String provinceCode,

            @Parameter(description = "开始日期，格式：yyyy-MM-dd")
            @RequestParam(required = false)  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,

            @Parameter(description = "结束日期，格式：yyyy-MM-dd")
            @RequestParam(required = false)  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate
    ) {
        return modelDailyTrendService.getModelStats(provinceCode, startDate, endDate);
    }

    @GetMapping("/trend")
    @Operation(summary = "调用趋势")
    public List<ModelDetailStatsVO> getModelDetailStats(
            @Parameter(description = "省份编码，不传则查全网")
            @RequestParam(required = false) String provinceCode,

            @Parameter(description = "模型类型")
            @RequestParam(required = false) String modelType,

            @Parameter(description = "开始日期，格式：yyyy-MM-dd")
            @RequestParam(required = false)  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,

            @Parameter(description = "结束日期，格式：yyyy-MM-dd")
            @RequestParam(required = false)  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate
    ) {
        return modelDailyTrendService.getModelDetailStats(provinceCode, modelType, startDate, endDate);
    }

    @GetMapping("/province-tokens")
    @Operation(summary = "二级单位Token总量(亿)")
    public List<ProvinceTokenStatsVO> getProvinceTokenStats(
            @Parameter(description = "开始日期，格式：yyyy-MM-dd")
            @RequestParam(required = false)  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,

            @Parameter(description = "结束日期，格式：yyyy-MM-dd")
            @RequestParam(required = false)  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate
    ) {
        return modelDailyTrendService.getProvinceTokenStats(startDate, endDate);
    }

    @GetMapping("/category-type-ratio")
    @Operation(summary = "模型类别")
    public List<ModelCategoryTypeRatioVO> getModelCategoryTypeRatio(
            @Parameter(description = "省份编码，不传则查全网")
            @RequestParam(required = false) String provinceCode,

            @Parameter(description = "开始日期，格式：yyyy-MM-dd")
            @RequestParam(required = false)  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,

            @Parameter(description = "结束日期，格式：yyyy-MM-dd")
            @RequestParam(required = false)  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate
    ) {
        return modelDailyTrendService.getModelCategoryTypeRatio(provinceCode, startDate, endDate);
    }

    @GetMapping("/call-detail")
    @Operation(summary = "查询模型调用明细")
    public List<ModelCallDetailVO> getModelCallDetail(
            @Parameter(description = "省份编码，不传则查全网")
            @RequestParam(required = false) String provinceCode,

            @Parameter(description = "开始日期，格式：yyyy-MM-dd")
            @RequestParam(required = false)  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,

            @Parameter(description = "结束日期，格式：yyyy-MM-dd")
            @RequestParam(required = false)  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate
    ) {
        return modelDailyTrendService.getModelCallDetail(provinceCode, startDate, endDate);
    }

    @GetMapping("/model-types")
    @Operation(summary = "查询模型类型下拉列表")
    public List<ModelTypeVO> getModelTypeList(
            @Parameter(description = "省份编码，不传则查全网")
            @RequestParam(required = false) String provinceCode,

            @Parameter(description = "开始日期，格式：yyyy-MM-dd")
            @RequestParam(required = false)  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,

            @Parameter(description = "结束日期，格式：yyyy-MM-dd")
            @RequestParam(required = false)  @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate
    ) {
        return modelDailyTrendService.getModelTypeList(provinceCode, startDate, endDate);
    }
}