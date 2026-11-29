package com.zifang.ctc.common.spi.asset;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/**
 * 数据对象字段描述 (仅元数据; ctc 不求值, 业务方自行求值数据权限).
 */
@JsonNaming(PropertyNamingStrategies.LowerCamelCaseStrategy.class)
public class AssetDataField {

    /** 字段编码 (在对象内唯一, 如 dept_id) */
    private String fieldCode;

    /** 字段名 (展示用) */
    private String fieldName;

    /** 数据类型 (string/number/date/...) */
    private String dataType;

    /** 描述 */
    private String description;

    public AssetDataField() {
    }

    public AssetDataField(String fieldCode, String fieldName, String dataType) {
        this.fieldCode = fieldCode;
        this.fieldName = fieldName;
        this.dataType = dataType;
    }

    public String getFieldCode() {
        return fieldCode;
    }

    public void setFieldCode(String fieldCode) {
        this.fieldCode = fieldCode;
    }

    public String getFieldName() {
        return fieldName;
    }

    public void setFieldName(String fieldName) {
        this.fieldName = fieldName;
    }

    public String getDataType() {
        return dataType;
    }

    public void setDataType(String dataType) {
        this.dataType = dataType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
