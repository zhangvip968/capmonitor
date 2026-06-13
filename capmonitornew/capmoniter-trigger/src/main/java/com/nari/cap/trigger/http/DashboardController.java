package com.nari.cap.trigger.http;

import com.nari.cap.domain.metric.model.entity.PromRegion;
import com.nari.cap.domain.metric.service.PromRegionService;
import com.nari.cap.domain.operationCenter.model.valobj.DashboardQueryRequestVO;
import com.nari.cap.domain.operationCenter.model.valobj.NationalDashboardVO;
import com.nari.cap.domain.operationCenter.model.valobj.OverallStatVO;
import com.nari.cap.domain.operationCenter.model.valobj.ProvinceDashboardVO;
import com.nari.cap.domain.operationCenter.service.DashboardService;
import com.nari.cap.types.common.DashboardConstant;
import com.nari.cap.types.common.Response;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 运营中心仪表盘控制器
 * <p>
 * 提供全网/省市页面仪表盘数据查询接口：
 * <ul>
 *   <li>POST /api/v1/dashboard/overallStats — 全网总体统计数据（不随区域变化）</li>
 *   <li>POST /api/v1/dashboard/national — 全网页面仪表盘数据</li>
 *   <li>POST /api/v1/dashboard/province — 省市页面仪表盘数据</li>
 * </ul>
 *
 * @see com.nari.cap.domain.operationCenter.service.DashboardService
 */
@RestController
@RequestMapping("/api/v1/dashboard")
@Slf4j
public class DashboardController {

    @Resource
    private DashboardService dashboardService;

    @Resource
    private PromRegionService promRegionService;

    /**
     * 全网总体统计数据查询
     * <p>
     * 查询默认全网数据，不跟前端传的区域发生改变。
     * 数据根据时间区间发生变化，end 作为即时查询的评估时间点。
     * 当指标查不到真实数据时，自动降级为模拟数据。
     *
     * @param request 查询请求参数，包含 start（必填）、end（必填）、step（可选，默认1d）
     * @return 全网总体统计卡片列表
     */
    @PostMapping("/overallStats")
    public Response<List<OverallStatVO>> overallStats(
            @RequestBody DashboardQueryRequestVO request) {
        if (StringUtils.isBlank(request.getStart())) {
            return Response.fail("start不能为空");
        }
        if (StringUtils.isBlank(request.getEnd())) {
            return Response.fail("end不能为空");
        }
        List<OverallStatVO> result = dashboardService.queryOverallStats(
                request.getRegionCode(),
                request.getStart(), request.getEnd(), request.getStep());
        return Response.success(result);
    }

    /**
     * 全网页面仪表盘数据查询
     * <p>
     * 根据时间区间查询全网页面的三大模块数据：
     * <ul>
     *   <li>总体统计 — 头部5个指标卡片的即时值与变化率</li>
     *   <li>算力运行趋势 — 近N天5个指标的折线图数据</li>
     *   <li>二级单位算力利用率 — 各省市算力平均利用率排名</li>
     * </ul>
     * 当指标查不到真实数据时，自动降级为模拟数据，确保页面始终可用。
     *
     * @param request 查询请求参数，包含 start（必填）、end（必填）、step（必填）
     * @return 全网页面仪表盘数据
     */
    @PostMapping("/national")
    public Response<NationalDashboardVO> nationalDashboard(
            @RequestBody DashboardQueryRequestVO request) {
        if (StringUtils.isBlank(request.getStart())) {
            return Response.fail("start不能为空");
        }
        if (StringUtils.isBlank(request.getEnd())) {
            return Response.fail("end不能为空");
        }
        if (StringUtils.isBlank(request.getStep())) {
            return Response.fail("step不能为空");
        }
        NationalDashboardVO result = dashboardService.queryNationalDashboard(
                request.getStart(), request.getEnd(), request.getStep());
        return Response.success(result);
    }

    /**
     * 省市页面仪表盘数据查询
     * <p>
     * 根据网省编码和时间区间查询省市页面的三大模块数据：
     * <ul>
     *   <li>总体统计 — 该省市头部5个指标卡片的即时值</li>
     *   <li>算力总体运行趋势 — 该省市近N天5个指标的折线图数据</li>
     *   <li>算力资源池运行趋势 — 该省市指定资源池近N天5个指标的折线图数据</li>
     * </ul>
     * 查询时自动注入 province 变量到 PromQL，实现按省市过滤。
     * 当指标查不到真实数据时，自动降级为模拟数据。
     *
     * @param request 查询请求参数，包含 regionCode（必填）、start（必填）、end（必填）、step（必填）、pool（可选）
     * @return 省市页面仪表盘数据
     */
    @PostMapping("/province")
    public Response<ProvinceDashboardVO> provinceDashboard(
            @RequestBody DashboardQueryRequestVO request) {
        if (StringUtils.isBlank(request.getRegionCode())) {
            return Response.fail("regionCode不能为空");
        }
        if (StringUtils.isBlank(request.getStart())) {
            return Response.fail("start不能为空");
        }
        if (StringUtils.isBlank(request.getEnd())) {
            return Response.fail("end不能为空");
        }
        if (StringUtils.isBlank(request.getStep())) {
            return Response.fail("step不能为空");
        }
        ProvinceDashboardVO result = dashboardService.queryProvinceDashboard(
                request.getRegionCode(), request.getStart(), request.getEnd(),
                request.getStep(), request.getPool());
        return Response.success(result);
    }

    /**
     * 查询区域列表（prom_region）
     * <p>
     * 根据条件查询启用的区域数据，支持按父编码、层级等过滤。
     * 不传参数时默认返回所有启用的区域。
     *
     * @param region 查询条件，可包含 parentCode、level 等字段
     * @return 区域列表
     */
    @PostMapping("/regions")
    public Response<List<PromRegion>> queryRegions(@RequestBody PromRegion region) {
        if (region == null) {
            region = new PromRegion();
        }
        region.setStatus(DashboardConstant.ENABLE);
        return Response.success(promRegionService.getList(region));
    }
}
