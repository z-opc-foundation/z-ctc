package com.zifang.ctc.common.spi.asset;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/**
 * 板块菜单条目 (板块上报 → ctc 落 z_ctc_app_menu, source_type=REPORT).
 */
@JsonNaming(PropertyNamingStrategies.LowerCamelCaseStrategy.class)
public class AssetMenu {

    /** 菜单编码 (在 appCode 内唯一) */
    private String menuCode;

    /** 菜单名称 */
    private String menuName;

    /** 父菜单编码 (一级菜单留空) */
    private String parentCode;

    /** 类型: MENU / GROUP / IFRAME / LINK (缺省 MENU) */
    private String menuType;

    /** antd icon 名称 (如 'UserOutlined') */
    private String icon;

    /** 路由路径 (如 '/task/list') */
    private String path;

    /** 同级排序, asc */
    private Integer sortOrder;

    /** 动态组件名 (前端按需 import, 可空) */
    private String component;

    /** 描述 */
    private String description;

    public AssetMenu() {
    }

    public AssetMenu(String menuCode, String menuName, String parentCode, String path, Integer sortOrder) {
        this.menuCode = menuCode;
        this.menuName = menuName;
        this.parentCode = parentCode;
        this.path = path;
        this.sortOrder = sortOrder;
    }

    public String getMenuCode() {
        return menuCode;
    }

    public void setMenuCode(String menuCode) {
        this.menuCode = menuCode;
    }

    public String getMenuName() {
        return menuName;
    }

    public void setMenuName(String menuName) {
        this.menuName = menuName;
    }

    public String getParentCode() {
        return parentCode;
    }

    public void setParentCode(String parentCode) {
        this.parentCode = parentCode;
    }

    public String getMenuType() {
        return menuType;
    }

    public void setMenuType(String menuType) {
        this.menuType = menuType;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getComponent() {
        return component;
    }

    public void setComponent(String component) {
        this.component = component;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
