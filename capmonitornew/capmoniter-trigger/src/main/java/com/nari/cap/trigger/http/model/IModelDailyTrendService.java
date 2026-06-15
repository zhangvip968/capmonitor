package com.nari.cap.trigger.http.model;

import com.baomidou.mybatisplus.extension.service.IService;
import com.nari.cap.trigger.http.model.ModelDailyTrend;
import com.nari.cap.trigger.http.model.ModelStatsVO;
import java.time.LocalDate;
import java.util.List;

public interface IModelDailyTrendService extends IService<ModelDailyTrend> {

    /**
     * 获取模型运营统计数据
     * @param provinceCode 省份编码
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 统计结果
     */
    ModelStatsVO getModelStats(String provinceCode, LocalDate startDate, LocalDate endDate);

    /**
     * 获取模型详情统计数据
     * @param provinceCode 省份编码
     * @param modelType 模型分类
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 模型详情列表
     */
    List<ModelDetailStatsVO> getModelDetailStats(String provinceCode, String modelType,
                                                 LocalDate startDate, LocalDate endDate);


    /**
     * 按省份统计Token数据
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 省份Token统计列表
     */
    List<ProvinceTokenStatsVO> getProvinceTokenStats(LocalDate startDate, LocalDate endDate);

    /**
     * 查询模型分类及其模型类型数量及占比
     * @param provinceCode 省份编码
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 模型分类类型占比列表
     */
    List<ModelCategoryTypeRatioVO> getModelCategoryTypeRatio(String provinceCode,
                                                             LocalDate startDate,
                                                             LocalDate endDate);

    /**
     * 查询模型调用明细
     * @param provinceCode 省份编码
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 模型调用明细列表
     */
    List<ModelCallDetailVO> getModelCallDetail(String provinceCode,
                                               LocalDate startDate,
                                               LocalDate endDate);

    /**
     * 查询去重模型类型下拉列表
     * @param provinceCode 省份编码
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 模型类型列表
     */
    List<ModelTypeVO> getModelTypeList(String provinceCode, LocalDate startDate, LocalDate endDate);
}