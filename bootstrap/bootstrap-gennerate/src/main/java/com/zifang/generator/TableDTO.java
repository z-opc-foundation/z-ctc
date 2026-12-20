package com.zifang.generator;

import java.util.ArrayList;
import com.zifang.util.core.lang.StringUtil;
import java.util.List;
import java.util.Objects;

/**
 * 表DTO
 * （2026-10-30 全仓去 Lombok：原 @Data 的合成成员在此显式展开；final 字段不生成 setter）
 */
public class TableDTO {
    public final String tableName;
    public final String entityName;
    public final String comment;
    private final List<ColumnDTO> columns = new ArrayList<>();
    public ColumnDTO primaryKey;

    public TableDTO(String tableName, String comment) {
        String trimmedName = Objects.requireNonNull(tableName, "表名不能为空").trim();
        if (trimmedName.isEmpty()) {
            throw new IllegalArgumentException("表名不能为空白");
        }
        this.tableName = trimmedName;
        this.comment = StringUtil.trimToEmpty(comment);
        this.entityName = underlineToCamelUpper(trimmedName);
    }

    private String underlineToCamelUpper(String str) {
        String camel = new ColumnDTO(str, "", 0, false, false, "").getJavaFieldName();
        return camel.isEmpty() ? "UnknownEntity" : Character.toUpperCase(camel.charAt(0)) + camel.substring(1);
    }

    public void addColumn(ColumnDTO column) {
        if (column != null) {
            columns.add(column);
            if (column.isPrimaryKey() && primaryKey == null) {
                primaryKey = column;
            }
        }
    }

    public List<ColumnDTO> getColumns() {
        return new ArrayList<>(columns);
    }

    public String getTableName() {
        return tableName;
    }

    public String getEntityName() {
        return entityName;
    }

    public String getComment() {
        return comment;
    }

    public ColumnDTO getPrimaryKey() {
        return primaryKey;
    }

    public void setPrimaryKey(ColumnDTO primaryKey) {
        this.primaryKey = primaryKey;
    }

    public void debugPrint() {
        System.out.println("=== TableDTO调试 ===");
        System.out.println("tableName: " + tableName);
        System.out.println("entityName: " + entityName);
        System.out.println("字段数: " + columns.size());
        System.out.println("===================");
    }

    @Override
    public String toString() {
        return "TableDTO(tableName=" + tableName + ", entityName=" + entityName
                + ", comment=" + comment + ", columns=" + getColumns()
                + ", primaryKey=" + primaryKey + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TableDTO)) return false;
        TableDTO other = (TableDTO) o;
        return Objects.equals(tableName, other.tableName)
                && Objects.equals(entityName, other.entityName)
                && Objects.equals(comment, other.comment)
                && Objects.equals(getColumns(), other.getColumns())
                && Objects.equals(primaryKey, other.primaryKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tableName, entityName, comment, getColumns(), primaryKey);
    }
}
