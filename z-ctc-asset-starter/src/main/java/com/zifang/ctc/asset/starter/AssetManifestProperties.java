package com.zifang.ctc.asset.starter;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 板块资产自上报配置 (板块侧).
 *
 * <p>典型配置:
 * <pre>
 * z:
 *   ctc:
 *     asset:
 *       enabled: true
 *       ctc-base-url: http://z-ctc:8889      # 4A 中心地址
 *       report-token: xxx                     # 与 ctc 的 z.ctc.asset.report-token 一致
 * </pre>
 */
@ConfigurationProperties(prefix = "z.ctc.asset")
public class AssetManifestProperties {

    /** 是否启用资产自上报 (默认关闭: 不配就不上报) */
    private boolean enabled = false;

    /** 4A 中心地址 */
    private String ctcBaseUrl;

    /** 服务间上报令牌 (与 ctc 侧一致) */
    private String reportToken;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getCtcBaseUrl() {
        return ctcBaseUrl;
    }

    public void setCtcBaseUrl(String ctcBaseUrl) {
        this.ctcBaseUrl = ctcBaseUrl;
    }

    public String getReportToken() {
        return reportToken;
    }

    public void setReportToken(String reportToken) {
        this.reportToken = reportToken;
    }
}
