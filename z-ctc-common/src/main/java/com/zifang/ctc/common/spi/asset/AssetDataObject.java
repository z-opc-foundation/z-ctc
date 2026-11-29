package com.zifang.ctc.common.spi.asset;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.util.ArrayList;
import java.util.List;

/**
 * 板块数据对象条目 (板块上报 → ctc 落 z_ctc_asset_data_object + z_ctc_spc_resource type=2).
 */
@JsonNaming(PropertyNamingStrategies.LowerCamelCaseStrategy.class)
public class AssetDataObject {

    /** 对象编码 (在 appCode 内唯一, 如 z_task_task) */
    private String objectCode;

    /** 对象名 (展示用) */
    private String objectName;

    /** 描述 */
    private String description;

    /** 字段描述清单 */
    private List<AssetDataField> fields = new ArrayList<>();

    public AssetDataObject() {
    }

    public AssetDataObject(String objectCode, String objectName, String description) {
        this.objectCode = objectCode;
        this.objectName = objectName;
        this.description = description;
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

    public List<AssetDataField> getFields() {
        return fields;
    }

    public void setFields(List<AssetDataField> fields) {
        this.fields = fields == null ? new ArrayList<>() : fields;
    }
}
