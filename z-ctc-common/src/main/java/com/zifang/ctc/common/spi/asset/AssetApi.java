package com.zifang.ctc.common.spi.asset;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/**
 * 板块接口条目 (板块上报 → ctc 落 z_ctc_spc_resource type=3).
 */
@JsonNaming(PropertyNamingStrategies.LowerCamelCaseStrategy.class)
public class AssetApi {

    /** HTTP 方法 (GET/POST/PUT/DELETE/PATCH) */
    private String method;

    /** 接口路径 (如 /api/task/{id}) */
    private String path;

    /** 接口说明 (取自注解 summary, 可空) */
    private String summary;

    /** 分组标签 (如 controller 名, 可空) */
    private String tag;

    public AssetApi() {
    }

    public AssetApi(String method, String path, String summary, String tag) {
        this.method = method;
        this.path = path;
        this.summary = summary;
        this.tag = tag;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }
}
