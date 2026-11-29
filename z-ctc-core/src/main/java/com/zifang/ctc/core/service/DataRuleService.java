package com.zifang.ctc.core.service;

import com.zifang.ctc.core.domain.entity.DataRuleDO;

import java.util.List;

/**
 * 数据权限规则服务: 4A 只存规则与分发, 不求值 (板块自行求值).
 *
 * <p>数据对象客体须先经板块资产上报登记 (z_ctc_asset_data_object)。
 */
public interface DataRuleService {

    /** 保存 (幂等 upsert: app×object×user 唯一), 客体未登记/范围非法即拒 */
    DataRuleDO save(DataRuleDO rule, String grantedBy, String grantedName);

    /** 规则查询 (app/object/user/status 可空过滤), 按更新时间倒序 */
    List<DataRuleDO> list(String appCode, String objectCode, String userId, Integer status);

    /** 下发: 某板块某用户 (可选某对象) 的生效规则 — AK/机器链路用 */
    List<DataRuleDO> forUser(String appCode, String userId, String objectCode);
}
