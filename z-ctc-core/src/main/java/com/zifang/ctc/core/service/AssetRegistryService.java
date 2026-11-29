package com.zifang.ctc.core.service;

import com.zifang.ctc.common.spi.asset.AssetManifest;
import com.zifang.ctc.common.spi.asset.AssetReportResult;
import com.zifang.ctc.core.domain.entity.AssetAppDO;
import com.zifang.ctc.core.domain.entity.AssetDataObjectDO;

import java.util.List;

/**
 * 板块资产注册表服务: 接收板块上报, 幂等落库并自动生成权限点.
 *
 * <p>落库三处:
 * <ul>
 *   <li>菜单 → z_ctc_app_menu (source_type=REPORT; 本轮未上报的旧 REPORT 菜单停用)</li>
 *   <li>接口/数据对象 → z_ctc_spc_resource (type=3/2, description='asset-report')</li>
 *   <li>台账 + 数据对象元数据 → z_ctc_asset_app / z_ctc_asset_data_object</li>
 * </ul>
 * 手工建的菜单 (source_type!=REPORT) 与手工建的权限点 (description!='asset-report') 永不被本服务触碰。
 */
public interface AssetRegistryService {

    /**
     * 上报 (幂等): 同 appCode 全量覆盖. 菜单 parentCode 悬空时按一级菜单落.
     *
     * @return 回执 (各类条数)
     */
    AssetReportResult report(AssetManifest manifest);

    /** 全部板块台账 (含停用), 按 app_code 排序 */
    List<AssetAppDO> listApps();

    /** 某板块的数据对象登记 (includeDisabled=false 只看启用) */
    List<AssetDataObjectDO> listDataObjects(String appCode, boolean includeDisabled);
}
