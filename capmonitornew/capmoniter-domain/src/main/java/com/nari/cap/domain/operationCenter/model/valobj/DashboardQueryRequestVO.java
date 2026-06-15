package com.nari.cap.domain.operationCenter.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 仪表盘查询请求参数VO
 * <p>
 * 用于全网/省市页面数据查询，
 * 包含时间区间和可选的省份编码、资源池参数。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardQueryRequestVO {

    /** 开始时间，如 "2026-05-10T00:00:00Z" */
    private String start;

    /** 结束时间，如 "2026-06-08T23:59:59Z" */
    private String end;

    /** 步长，如 "1d"、"1h" */
    private String step;

    /** 网省编码，如 "320000"（江苏省）；不传时查询全网 */
    private String regionCode;

    /** 资源池名称，如 "910B池"；仅省市页面资源池趋势使用 */
    private String pool;
}
