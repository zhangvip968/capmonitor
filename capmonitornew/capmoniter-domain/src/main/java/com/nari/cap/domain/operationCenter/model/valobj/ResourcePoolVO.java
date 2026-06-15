package com.nari.cap.domain.operationCenter.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 资源池信息VO
 * <p>
 * 封装算力资源池的基础属性，用于前端下拉选择。
 * 当前数据为写死配置，后续可扩展为数据库动态管理。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResourcePoolVO {

    /** 资源池编码，如 "910B" */
    private String poolCode;

    /** 资源池名称，如 "910B池" */
    private String poolName;

    /** 资源池类型，如 "GPU"、"CPU" */
    private String poolType;

    /** 资源池描述 */
    private String description;

    /** 排序号，用于前端下拉列表展示顺序 */
    private Integer sortOrder;

    /** 状态：1-启用，0-禁用 */
    private Integer status;
}
