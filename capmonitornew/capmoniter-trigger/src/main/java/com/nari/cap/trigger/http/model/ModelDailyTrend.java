package com.nari.cap.trigger.http.model;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("model_daily_trend")
@Schema(description = "模型每日调用趋势实体")
public class ModelDailyTrend {

    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "省份编码")
    private String provinceCode;

    @Schema(description = "省份名称")
    private String provinceName;

    @Schema(description = "模型分类")
    private String modelCategory;

    @Schema(description = "模型类型")
    private String modelType;

    @Schema(description = "统计日期")
    private LocalDate statDate;

    @Schema(description = "统计周期起始日期")
    private LocalDate statWeekStart;

    @Schema(description = "统计周期结束日期")
    private LocalDate statWeekEnd;

    @Schema(description = "模型并发数")
    private Integer modelConcurrency;

    @Schema(description = "调用次数(次)")
    private Long totalInvocations;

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

    @Schema(description = "状态: 1-有效 0-禁用")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}