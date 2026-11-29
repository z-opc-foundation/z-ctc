package com.zifang.ctc.core.domain.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.ctc.core.domain.entity.AssetDataObjectDO;

import java.util.List;

/**
 * 板块数据对象 Mapper.
 */
public interface AssetDataObjectMapper extends BaseMapper<AssetDataObjectDO> {

    default AssetDataObjectDO selectByAppAndCode(String appCode, String objectCode) {
        return selectOne(new QueryWrapper<AssetDataObjectDO>()
                .eq("app_code", appCode)
                .eq("object_code", objectCode)
                .last("LIMIT 1"));
    }

    default List<AssetDataObjectDO> selectByAppCode(String appCode, boolean includeDisabled) {
        QueryWrapper<AssetDataObjectDO> qw = new QueryWrapper<AssetDataObjectDO>().eq("app_code", appCode);
        if (!includeDisabled) {
            qw.eq("status", 1);
        }
        qw.orderByAsc("object_code");
        return selectList(qw);
    }
}
