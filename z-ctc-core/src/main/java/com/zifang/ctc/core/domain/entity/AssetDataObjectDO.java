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
 * 板块数据对象: 数据权限的客体登记 (板块上报, ctc 只存元数据不求值).
 *
 * <p>fields_json 为字段描述清单 (JSON 数组: fieldCode/fieldName/dataType/description)。
 * 数据权限规则 (谁对哪个对象有什么范围) 由数据权限模块按本登记分发, 业务方自行求值。
 */
@BizModel(name = "板块数据对象", module = "z-ctc", description = "板块数据对象登记 (数据权限客体).")
@TableName("z_ctc_asset_data_object")
public class AssetDataObjectDO implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @BizField(name = "主键", type = BizField.FieldType.INTEGER)
    private Long id;

    @TableField("domain_code")
    @BizField(name = "板块所属域编码", type = BizField.FieldType.STRING)
    private String domainCode;

    @TableField("app_code")
    @BizField(name = "应用编码", type = BizField.FieldType.STRING)
    private String appCode;

    @TableField("object_code")
    @BizField(name = "对象编码 (在 app 内唯一, 如 z_task_task)", type = BizField.FieldType.STRING)
    private String objectCode;

    @TableField("object_name")
    @BizField(name = "对象名", type = BizField.FieldType.STRING)
    private String objectName;

    @TableField("description")
    @BizField(name = "描述", type = BizField.FieldType.STRING)
    private String description;

    @TableField("fields_json")
    @BizField(name = "字段描述清单 (JSON 数组)", type = BizField.FieldType.STRING)
    private String fieldsJson;

    @TableField("status")
    @BizField(name = "状态: 0=停用 1=启用", type = BizField.FieldType.INTEGER)
    private Integer status;

    @TableField("reported_at")
    @BizField(name = "最近上报时间", type = BizField.FieldType.DATETIME)
    private LocalDateTime reportedAt;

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

    public String getObjectCode() {
        return objectCode;
    }

    public void setObjectCode(String objectCode) {
        this.objectCode = objectCode;
    }

    public String getObjectName() {
        return objectName;
    }

    public void setObjectName(String objectName) {
        this.objectName = objectName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getFieldsJson() {
        return fieldsJson;
    }

    public void setFieldsJson(String fieldsJson) {
        this.fieldsJson = fieldsJson;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getReportedAt() {
        return reportedAt;
    }

    public void setReportedAt(LocalDateTime reportedAt) {
        this.reportedAt = reportedAt;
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
