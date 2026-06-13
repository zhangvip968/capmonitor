package com.nari.cap.trigger.http.model;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nari.cap.trigger.http.model.ModelDailyTrend;
import com.nari.cap.trigger.http.model.ModelStatsVO;
import com.nari.cap.trigger.http.model.ProvinceTokenStatsVO;
import com.nari.cap.trigger.http.model.ModelCallDetailVO;
import com.nari.cap.trigger.http.model.ModelTypeVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDate;
import java.util.List;

@Mapper
public interface ModelDailyTrendMapper extends BaseMapper<ModelDailyTrend> {

    /**
     * 获取模型运营统计数据
     * @param provinceCode 省份编码
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 统计结果
     */
    ModelStatsVO getModelStats(@Param("provinceCode") String provinceCode,
                               @Param("startDate") LocalDate startDate,
                               @Param("endDate") LocalDate endDate);

    /**
     * 获取上周同期的调用总量
     * @param provinceCode 省份编码
     * @param lastWeekStart 上周开始日期
     * @param lastWeekEnd 上周结束日期
     * @return 调用总量
     */
    Long getLastWeekTotalInvocations(@Param("provinceCode") String provinceCode,
                                     @Param("lastWeekStart") LocalDate lastWeekStart,
                                     @Param("lastWeekEnd") LocalDate lastWeekEnd);


    /**
     * 获取模型详情统计数据
     * @param provinceCode 省份编码
     * @param modelType 模型
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 模型详情列表
     */
    List<ModelDetailStatsVO> getModelDetailStats(@Param("provinceCode") String provinceCode,
                                                 @Param("modelType") String modelType,
                                                 @Param("startDate") LocalDate startDate,
                                                 @Param("endDate") LocalDate endDate);

    /**
     * 按省份统计Token数据
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 省份Token统计列表
     */
    List<ProvinceTokenStatsVO> getProvinceTokenStats(@Param("startDate") LocalDate startDate,
                                                     @Param("endDate") LocalDate endDate);

    /**
     * 查询模型分类及其模型类型数量及占比（model_type 去重）
     * @param provinceCode 省份编码
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 模型分类类型占比列表
     */
    List<ModelCategoryTypeRatioVO> getModelCategoryTypeRatio(@Param("provinceCode") String provinceCode,
                                                             @Param("startDate") LocalDate startDate,
                                                             @Param("endDate") LocalDate endDate);

    /**
     * 查询模型调用明细
     * @param provinceCode 省份编码
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 模型调用明细列表
     */
    List<ModelCallDetailVO> getModelCallDetail(@Param("provinceCode") String provinceCode,
                                               @Param("startDate") LocalDate startDate,
                                               @Param("endDate") LocalDate endDate);

    /**
     * 查询去重模型类型下拉列表
     * @param provinceCode 省份编码
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 模型类型列表
     */
    List<ModelTypeVO> getModelTypeList(@Param("provinceCode") String provinceCode,
                                       @Param("startDate") LocalDate startDate,
                                       @Param("endDate") LocalDate endDate);
}