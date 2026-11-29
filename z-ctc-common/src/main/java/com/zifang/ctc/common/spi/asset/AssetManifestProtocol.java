package com.zifang.ctc.common.spi.asset;

/**
 * 板块资产上报协议常量 (板块 → 4A 中心).
 */
public final class AssetManifestProtocol {

    /** 协议版本, 不匹配 ctc 拒绝该上报 */
    public static final String PROTOCOL_VERSION = "1.0";

    /** 服务间上报令牌请求头 */
    public static final String TOKEN_HEADER = "X-Asset-Token";

    private AssetManifestProtocol() {
    }
}
