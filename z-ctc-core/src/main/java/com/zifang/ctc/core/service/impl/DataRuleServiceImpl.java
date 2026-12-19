package com.zifang.ctc.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.ctc.core.domain.entity.DataRuleDO;
import com.zifang.ctc.core.domain.mapper.AssetDataObjectMapper;
import com.zifang.ctc.core.domain.mapper.DataRuleMapper;
import com.zifang.ctc.core.service.DataRuleService;
import com.zifang.util.core.lang.StringUtil;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 数据权限规则服务实现.
 *
 * <p>保存即校验客体登记 (数据对象须已上报), 范围枚举 ALL/DEPT/SELF/CUSTOM,
 * DEPT 必带 deptIds、CUSTOM 必带 customFilter; 语义求值在业务板块 (铁律)。
 */
@Service
public class DataRuleServiceImpl implements DataRuleService {

    private static final Logger log = LogManager.getLogger(DataRuleServiceImpl.class);

    private static final Set<String> SCOPES = Set.of(
            DataRuleDO.SCOPE_ALL, DataRuleDO.SCOPE_DEPT, DataRuleDO.SCOPE_SELF, DataRuleDO.SCOPE_CUSTOM);

    private final DataRuleMapper dataRuleMapper;
    private final AssetDataObjectMapper assetDataObjectMapper;

    public DataRuleServiceImpl(DataRuleMapper dataRuleMapper, AssetDataObjectMapper assetDataObjectMapper) {
        this.dataRuleMapper = dataRuleMapper;
        this.assetDataObjectMapper = assetDataObjectMapper;
    }

    @Override
    @Transactional
    public DataRuleDO save(DataRuleDO rule, String grantedBy, String grantedName) {
        if (rule == null || isBlank(rule.getAppCode()) || isBlank(rule.getObjectCode())
                || isBlank(rule.getUserId())) {
            throw new IllegalArgumentException("appCode/objectCode/userId 必填");
        }
        if (assetDataObjectMapper.selectByAppAndCode(rule.getAppCode().trim(), rule.getObjectCode().trim()) == null) {
            throw new IllegalArgumentException("数据对象未登记: " + rule.getAppCode() + "/" + rule.getObjectCode()
                    + " (须板块先经资产自上报登记)");
        }
        String scope = rule.getDataScope() == null ? "" : rule.getDataScope().trim().toUpperCase();
        if (!SCOPES.contains(scope)) {
            throw new IllegalArgumentException("dataScope 只支持 ALL/DEPT/SELF/CUSTOM");
        }
        if (DataRuleDO.SCOPE_DEPT.equals(scope) && isBlank(rule.getDeptIds())) {
            throw new IllegalArgumentException("DEPT 范围必须带 deptIds");
        }
        if (DataRuleDO.SCOPE_CUSTOM.equals(scope) && isBlank(rule.getCustomFilter())) {
            throw new IllegalArgumentException("CUSTOM 范围必须带 customFilter 模板");
        }
        DataRuleDO existing = dataRuleMapper.selectByAppObjectUser(
                rule.getAppCode().trim(), rule.getObjectCode().trim(), rule.getUserId().trim());
        boolean insert = existing == null;
        if (insert) {
            existing = new DataRuleDO();
            existing.setAppCode(rule.getAppCode().trim());
            existing.setObjectCode(rule.getObjectCode().trim());
            existing.setUserId(rule.getUserId().trim());
            existing.setCreatedAt(LocalDateTime.now());
        }
        existing.setTenantCode(rule.getTenantCode());
        existing.setUserName(rule.getUserName());
        existing.setDataScope(scope);
        existing.setDeptIds(rule.getDeptIds());
        existing.setCustomFilter(rule.getCustomFilter());
        existing.setStatus(rule.getStatus() == null ? 1 : rule.getStatus());
        existing.setGrantedBy(grantedBy);
        existing.setGrantedName(grantedName);
        existing.setUpdatedAt(LocalDateTime.now());
        if (insert) {
            dataRuleMapper.insert(existing);
        } else {
            dataRuleMapper.updateById(existing);
        }
        log.info("[DataRule] 规则保存: app={} object={} user={} scope={}",
                existing.getAppCode(), existing.getObjectCode(), existing.getUserId(), existing.getDataScope());
        return existing;
    }

    @Override
    public List<DataRuleDO> list(String appCode, String objectCode, String userId, Integer status) {
        QueryWrapper<DataRuleDO> qw = new QueryWrapper<>();
        if (!isBlank(appCode)) qw.eq("app_code", appCode.trim());
        if (!isBlank(objectCode)) qw.eq("object_code", objectCode.trim());
        if (!isBlank(userId)) qw.eq("user_id", userId.trim());
        if (status != null) qw.eq("status", status);
        qw.orderByDesc("updated_at");
        return dataRuleMapper.selectList(qw);
    }

    @Override
    public List<DataRuleDO> forUser(String appCode, String userId, String objectCode) {
        if (isBlank(appCode) || isBlank(userId)) {
            throw new IllegalArgumentException("appCode/userId 必填");
        }
        return dataRuleMapper.selectForUser(appCode.trim(), userId.trim(),
                isBlank(objectCode) ? null : objectCode.trim());
    }

    private static boolean isBlank(String s) {
        return StringUtil.isBlank(s);
    }
}
