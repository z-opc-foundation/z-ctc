package com.zifang.ctc.core.domain.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.ctc.core.domain.entity.AssetAppDO;

/**
 * 板块资产账 Mapper.
 */
public interface AssetAppMapper extends BaseMapper<AssetAppDO> {

    default AssetAppDO selectByAppCode(String appCode) {
        return selectOne(new QueryWrapper<AssetAppDO>()
                .eq("app_code", appCode)
                .last("LIMIT 1"));
    }
}
