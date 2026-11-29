package com.zifang.ctc.common.spi.asset;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.util.ArrayList;
import java.util.List;

/**
 * 板块资产上报报文 (板块 → ctc): 板块把自己「有哪些菜单 / 接口 / 数据对象」上报到 4A 中心.
 *
 * <p>标准协议端点 POST /api/ctc/asset/manifest 接收本对象 (幂等: 同 appCode 覆盖更新;
 * 菜单落 z_ctc_app_menu source_type=REPORT, 接口/数据对象落 z_ctc_spc_resource type=3/2)。
 */
@JsonNaming(PropertyNamingStrategies.LowerCamelCaseStrategy.class)
public class AssetManifest {

    /** 协议版本, 不匹配 ctc 拒绝该上报 */
    private String protocolVersion = AssetManifestProtocol.PROTOCOL_VERSION;

    /** 板块所属域编码 (全平台唯一, 如 z-task) */
    private String domainCode;

    /** 应用编码 (资源归属键, 缺省同 domainCode) */
    private String appCode;

    /** 应用名称 (展示用) */
    private String appName;

    /** 菜单清单 (树形扁平条目, parentCode 关联) */
    private List<AssetMenu> menus = new ArrayList<>();

    /** 接口清单 (自动发现 + 手工补充合并后的结果) */
    private List<AssetApi> apis = new ArrayList<>();

    /** 数据对象清单 */
    private List<AssetDataObject> dataObjects = new ArrayList<>();

    public AssetManifest() {
    }

    public String getProtocolVersion() {
        return protocolVersion;
    }

    public void setProtocolVersion(String protocolVersion) {
        this.protocolVersion = protocolVersion;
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

    public List<AssetMenu> getMenus() {
        return menus;
    }

    public void setMenus(List<AssetMenu> menus) {
        this.menus = menus == null ? new ArrayList<>() : menus;
    }

    public List<AssetApi> getApis() {
        return apis;
    }

    public void setApis(List<AssetApi> apis) {
        this.apis = apis == null ? new ArrayList<>() : apis;
    }

    public List<AssetDataObject> getDataObjects() {
        return dataObjects;
    }

    public void setDataObjects(List<AssetDataObject> dataObjects) {
        this.dataObjects = dataObjects == null ? new ArrayList<>() : dataObjects;
    }
}
