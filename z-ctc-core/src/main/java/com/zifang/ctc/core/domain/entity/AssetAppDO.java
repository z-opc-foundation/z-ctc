package com.zifang.ctc.core.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizModel;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 板块资产账 (台账): 某板块最近一次资产上报的总账 — 各板块「知道自己有啥」的 4A 视角.
 *
 * <p>明细不在此表: 菜单落 z_ctc_app_menu (source_type=REPORT), 接口/数据对象权限点落
 * z_ctc_spc_resource (type=3/2, description='asset-report'), 数据对象字段落
 * z_ctc_asset_data_object。
 */
@BizModel(name = "板块资产账", module = "z-ctc", description = "板块资产上报台账.")
@TableName("z_ctc_asset_app")
public class AssetAppDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @BizField(name = "主键", type = BizField.FieldType.INTEGER)
    private Long id;

    @TableField("domain_code")
    @BizField(name = "板块所属域编码", type = BizField.FieldType.STRING)
    private String domainCode;

    @TableField("app_code")
    @BizField(name = "应用编码 (全局唯一)", type = BizField.FieldType.STRING)
    private String appCode;

    @TableField("app_name")
    @BizField(name = "应用名称", type = BizField.FieldType.STRING)
    private String appName;

    @TableField("protocol_version")
    @BizField(name = "协议版本", type = BizField.FieldType.STRING)
    private String protocolVersion;

    @TableField("menu_count")
    @BizField(name = "最近上报菜单数", type = BizField.FieldType.INTEGER)
    private Integer menuCount;

    @TableField("api_count")
    @BizField(name = "最近上报接口数", type = BizField.FieldType.INTEGER)
    private Integer apiCount;

    @TableField("data_object_count")
    @BizField(name = "最近上报数据对象数", type = BizField.FieldType.INTEGER)
    private Integer dataObjectCount;

    @TableField("last_reported_at")
    @BizField(name = "最近上报时间", type = BizField.FieldType.DATETIME)
    private LocalDateTime lastReportedAt;

    @TableField("status")
    @BizField(name = "状态: 0=停用 1=启用", type = BizField.FieldType.INTEGER)
    private Integer status;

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

    public String getDomainCode() {
        return domainCode;
    }

    public void setDomainCode(String domainCode) {
        this.domainCode = domainCode;
    }

    public String getAppCode() {
        return appCode;
    }

    public void setAppCode(String appCode) {
        this.appCode = appCode;
    }

    public String getAppName() {
        return appName;
    }

    public void setAppName(String appName) {
        this.appName = appName;
    }

    public String getProtocolVersion() {
        return protocolVersion;
    }

    public void setProtocolVersion(String protocolVersion) {
        this.protocolVersion = protocolVersion;
    }

    public Integer getMenuCount() {
        return menuCount;
    }

    public void setMenuCount(Integer menuCount) {
        this.menuCount = menuCount;
    }

    public Integer getApiCount() {
        return apiCount;
    }

    public void setApiCount(Integer apiCount) {
        this.apiCount = apiCount;
    }

    public Integer getDataObjectCount() {
        return dataObjectCount;
    }

    public void setDataObjectCount(Integer dataObjectCount) {
        this.dataObjectCount = dataObjectCount;
    }

    public LocalDateTime getLastReportedAt() {
        return lastReportedAt;
    }

    public void setLastReportedAt(LocalDateTime lastReportedAt) {
        this.lastReportedAt = lastReportedAt;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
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
