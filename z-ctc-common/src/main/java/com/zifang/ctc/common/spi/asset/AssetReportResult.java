package com.zifang.ctc.common.spi.asset;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/**
 * 板块资产上报回执 (ctc → 板块): 各类资产落库条数与权限点生成数.
 */
@JsonNaming(PropertyNamingStrategies.LowerCamelCaseStrategy.class)
public class AssetReportResult {

    private String appCode;

    private int menus;

    private int apis;

    private int dataObjects;

    /** 同步生成的权限点条数 (z_ctc_spc_resource 新增+更新) */
    private int resourcesUpserted;

    /** 因本轮未上报而被停用的旧上报条数 (菜单/接口/数据对象合计) */
    private int staleDisabled;

    public String getAppCode() {
        return appCode;
    }

    public void setAppCode(String appCode) {
        this.appCode = appCode;
    }

    public int getMenus() {
        return menus;
    }

    public void setMenus(int menus) {
        this.menus = menus;
    }

    public int getApis() {
        return apis;
    }

    public void setApis(int apis) {
        this.apis = apis;
    }

    public int getDataObjects() {
        return dataObjects;
    }

    public void setDataObjects(int dataObjects) {
        this.dataObjects = dataObjects;
    }

    public int getResourcesUpserted() {
        return resourcesUpserted;
    }

    public void setResourcesUpserted(int resourcesUpserted) {
        this.resourcesUpserted = resourcesUpserted;
    }

    public int getStaleDisabled() {
        return staleDisabled;
    }

    public void setStaleDisabled(int staleDisabled) {
        this.staleDisabled = staleDisabled;
    }
}
