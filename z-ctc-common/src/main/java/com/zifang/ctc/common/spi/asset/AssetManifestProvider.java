package com.zifang.ctc.common.spi.asset;

import java.util.ArrayList;
import java.util.List;

/**
 * 板块资产上报 SPI: 板块实现本接口声明「自己有啥」(菜单 / 数据对象 / 接口前缀),
 * 接口清单由装配层按 {@link #apiPrefixes()} 从宿主 Spring MVC 自动发现, 板块不必手抄.
 *
 * <p>一个宿主 JVM 可同时挂多个板块的 provider (如 aio 形态), 每个 provider 在
 * 4A 中心各占一个 appCode 的资产账 (按 appCode 幂等覆盖)。
 */
public interface AssetManifestProvider {

    /** 板块所属域编码 (全平台唯一) */
    String domainCode();

    /** 应用编码 (资源归属键, 通常同 domainCode) */
    default String appCode() {
        return domainCode();
    }

    /** 应用名称 (展示用) */
    default String appName() {
        return domainCode();
    }

    /** 板块菜单清单 (树形扁平条目, parentCode 关联) */
    List<AssetMenu> menus();

    /** 板块数据对象清单 (数据权限用; 无则空表) */
    default List<AssetDataObject> dataObjects() {
        return new ArrayList<>();
    }

    /** 手工补充的接口条目 (自动发现覆盖不到的, 默认空) */
    default List<AssetApi> extraApis() {
        return new ArrayList<>();
    }

    /** 自动发现接口的路径前缀 (如 /api/task; 空表 = 该板块不上报接口) */
    List<String> apiPrefixes();

    /** 同域多 provider 时先来后到, 数字小者先上报 */
    default int order() {
        return 100;
    }
}
