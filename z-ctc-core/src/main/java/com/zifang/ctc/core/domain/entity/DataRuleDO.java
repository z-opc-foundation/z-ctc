package com.zifang.ctc.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizModel;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 数据权限规则: 谁 × 对哪个数据对象 × 什么范围 (ALL/DEPT/SELF/CUSTOM).
 *
 * <p>4A 只存规则与分发, 不求值 — 业务板块取规则后自行求值 (2026-11-28 定案的口径)。
 * 数据对象客体须先经板块资产上报登记 (z_ctc_asset_data_object)。
 */
@BizModel(name = "数据权限规则", module = "z-ctc", description = "数据权限规则 (板块自行求值).")
@TableName("z_ctc_data_rule")
@JsonNaming(PropertyNamingStrategies.LowerCamelCaseStrategy.class)
public class DataRuleDO implements Serializable {

    public static final String SCOPE_ALL = "ALL";
    public static final String SCOPE_DEPT = "DEPT";
    public static final String SCOPE_SELF = "SELF";
    public static final String SCOPE_CUSTOM = "CUSTOM";

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @BizField(name = "主键", type = BizField.FieldType.INTEGER)
    private Long id;

    @TableField("tenant_code")
    @BizField(name = "租户编码 (空=平台级)", type = BizField.FieldType.STRING)
    private String tenantCode;

    @TableField("app_code")
    @BizField(name = "板块应用编码", type = BizField.FieldType.STRING)
    private String appCode;

    @TableField("object_code")
    @BizField(name = "数据对象编码", type = BizField.FieldType.STRING)
    private String objectCode;

    @TableField("user_id")
    @BizField(name = "用户标识", type = BizField.FieldType.STRING)
    private String userId;

    @TableField("user_name")
    @BizField(name = "用户姓名", type = BizField.FieldType.STRING)
    private String userName;

    @TableField("data_scope")
    @BizField(name = "数据范围: ALL/DEPT/SELF/CUSTOM", type = BizField.FieldType.STRING)
    private String dataScope;

    @TableField("dept_ids")
    @BizField(name = "DEPT 范围的部门 ID 清单 (CSV)", type = BizField.FieldType.STRING)
    private String deptIds;

    @TableField("custom_filter")
    @BizField(name = "CUSTOM 范围的过滤模板 (板块求值)", type = BizField.FieldType.STRING)
    private String customFilter;

    @TableField("status")
    @BizField(name = "状态: 0=停用 1=生效", type = BizField.FieldType.INTEGER)
    private Integer status;

    @TableField("granted_by")
    @BizField(name = "授权人", type = BizField.FieldType.STRING)
    private String grantedBy;

    @TableField("granted_name")
    @BizField(name = "授权人姓名", type = BizField.FieldType.STRING)
    private String grantedName;

    @TableField("created_at")
    @BizField(name = "创建时间", type = BizField.FieldType.DATETIME)
    private LocalDateTime createdAt;

    @TableField("updated_at")
    @BizField(name = "更新时间", type = BizField.FieldType.DATETIME)
    private LocalDateTime updatedAt;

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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
