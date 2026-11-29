package com.zifang.ctc.client.model;

import java.io.Serializable;

/**
 * 数据权限规则。字段与 4A 中心的 {@code DataRuleDO} 对齐 (camelCase 契约)。
 *
 * <p>4A 只存规则与分发, 不求值 — ALL/DEPT/SELF 语义与 CUSTOM 的 {@code customFilter}
 * 模板 (SpEL 占位) 都由业务板块自行求值。
 */
public class ZCtcDataRule implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String tenantCode;
    private String appCode;
    private String objectCode;
    private String userId;
    private String userName;
    /** ALL / DEPT / SELF / CUSTOM */
    private String dataScope;
    /** DEPT 范围的部门 ID 清单 (CSV, 语义由板块解释) */
    private String deptIds;
    /** CUSTOM 范围的过滤模板 (板块求值) */
    private String customFilter;
    private Integer status;
    private String grantedBy;
    private String grantedName;
    private String createdAt;
    private String updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTenantCode() {
        return tenantCode;
    }

    public void setTenantCode(String tenantCode) {
        this.tenantCode = tenantCode;
    }

    public String getAppCode() {
        return appCode;
    }

    public void setAppCode(String appCode) {
        this.appCode = appCode;
    }

    public String getObjectCode() {
        return objectCode;
    }

    public void setObjectCode(String objectCode) {
        this.objectCode = objectCode;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getDataScope() {
        return dataScope;
    }

    public void setDataScope(String dataScope) {
        this.dataScope = dataScope;
    }

    public String getDeptIds() {
        return deptIds;
    }

    public void setDeptIds(String deptIds) {
        this.deptIds = deptIds;
    }

    public String getCustomFilter() {
        return customFilter;
    }

    public void setCustomFilter(String customFilter) {
        this.customFilter = customFilter;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getGrantedBy() {
        return grantedBy;
    }

    public void setGrantedBy(String grantedBy) {
        this.grantedBy = grantedBy;
    }

    public String getGrantedName() {
        return grantedName;
    }

    public void setGrantedName(String grantedName) {
        this.grantedName = grantedName;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
