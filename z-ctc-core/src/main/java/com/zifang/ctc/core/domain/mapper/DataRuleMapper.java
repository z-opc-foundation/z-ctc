package com.zifang.ctc.core.domain.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.ctc.core.domain.entity.DataRuleDO;

import java.util.List;

/**
 * 数据权限规则 Mapper.
 */
public interface DataRuleMapper extends BaseMapper<DataRuleDO> {

    default DataRuleDO selectByAppObjectUser(String appCode, String objectCode, String userId) {
        return selectOne(new QueryWrapper<DataRuleDO>()
                .eq("app_code", appCode)
                .eq("object_code", objectCode)
                .eq("user_id", userId)
                .last("LIMIT 1"));
    }

    default List<DataRuleDO> selectForUser(String appCode, String userId, String objectCode) {
        QueryWrapper<DataRuleDO> qw = new QueryWrapper<DataRuleDO>()
                .eq("app_code", appCode)
                .eq("user_id", userId)
                .eq("status", 1);
        if (objectCode != null && !objectCode.isEmpty()) {
            qw.eq("object_code", objectCode);
        }
        qw.orderByAsc("object_code");
        return selectList(qw);
    }
}
