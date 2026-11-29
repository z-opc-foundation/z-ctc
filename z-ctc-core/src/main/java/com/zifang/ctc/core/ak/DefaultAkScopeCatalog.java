package com.zifang.ctc.core.ak;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zifang.ctc.core.ak.model.AkScope;
import com.zifang.ctc.core.ak.model.AkScopeDomain;
import com.zifang.ctc.core.ak.model.AkScopeNode;
import com.zifang.ctc.core.domain.entity.AssetAppDO;
import com.zifang.ctc.core.domain.entity.ResourceDO;
import com.zifang.ctc.core.domain.mapper.AssetAppMapper;
import com.zifang.ctc.core.domain.mapper.ResourceMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AK 范围目录：静态受控域 (KB/ONTOLOGY/SYSTEM) + 各板块资产上报生成的动态域。
 *
 * <p>动态域 = z_ctc_spc_resource type=3 (接口) 按 app_code 分组 — 各板块经资产自上报
 * 「知道自己有啥」之后, AK 的 scope 目录随之自动生长, 无需手工登记。
 * 授权动作固定 CALL; 资源粒度: {@code *} (全域全部) / {@code /*} (板块全接口) /
 * 精确接口路径 / {@code 前缀 /*}。
 */
@Component
public class DefaultAkScopeCatalog implements AkScopeCatalog {

    /** 动态域缓存秒数: 树/校验频繁读, 板块资产低频变 */
    private static final long DYNAMIC_TTL_MS = 5_000L;

    private static final Map<String, List<String>> ACTIONS = new LinkedHashMap<>();

    static {
        ACTIONS.put("KB", Arrays.asList("READ", "WRITE", "CALL"));
        ACTIONS.put("ONTOLOGY", Arrays.asList("READ", "MODEL", "CALL"));
        ACTIONS.put("SYSTEM", Arrays.asList("VERIFY"));
    }

    @Autowired(required = false)
    private ResourceMapper resourceMapper;

    @Autowired(required = false)
    private AssetAppMapper assetAppMapper;

    private final Map<String, List<AkScopeNode>> dynamicCache = new ConcurrentHashMap<>();
    private final Map<String, String> displayNames = new ConcurrentHashMap<>();
    private volatile long dynamicLoadedAt = 0L;
    private final Object dynamicLock = new Object();

    @Override
    public List<AkScopeDomain> tree() {
        List<AkScopeDomain> result = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : ACTIONS.entrySet()) {
            AkScopeDomain domain = new AkScopeDomain();
            domain.setDomain(entry.getKey());
            domain.setDisplayName(entry.getKey());
            for (String action : entry.getValue()) {
                AkScopeNode node = new AkScopeNode();
                node.setName(action + " / 全部资源");
                node.setScope(new AkScope(entry.getKey(), action, "*", null));
                domain.getNodes().add(node);
            }
            result.add(domain);
        }
        Map<String, List<AkScopeNode>> dynamic = dynamicDomains();
        for (Map.Entry<String, List<AkScopeNode>> entry : dynamic.entrySet()) {
            AkScopeDomain domain = new AkScopeDomain();
            domain.setDomain(entry.getKey());
            domain.setDisplayName(displayNames.getOrDefault(entry.getKey(), entry.getKey()));
            domain.getNodes().add(entry.getValue().get(0)); // /* 全接口节点在最前
            List<AkScopeNode> rest = entry.getValue().subList(1, entry.getValue().size());
            domain.getNodes().addAll(rest);
            result.add(domain);
        }
        return result;
    }

    @Override
    public void validate(AkScope source) {
        AkScope scope = AkCallPayloadSanitizer.normalize(source);
        List<String> actions = ACTIONS.get(scope.getDomain());
        if (actions == null) {
            validateDynamic(scope);
            return;
        }
        if (!actions.contains(scope.getAction())) {
            throw new IllegalArgumentException("未注册的 scope domain/action");
        }
    }

    /** 动态域校验: 必须是已上报板块的 CALL 域, 资源为全域/全接口/精确路径/前缀通配 */
    private void validateDynamic(AkScope scope) {
        if (!"CALL".equals(scope.getAction())) {
            throw new IllegalArgumentException("板块动态域只支持 CALL 动作");
        }
        Map<String, List<AkScopeNode>> dynamic = dynamicDomains();
        if (!dynamic.containsKey(scope.getDomain())) {
            throw new IllegalArgumentException("未注册的 scope domain/action");
        }
        String resource = scope.getResource();
        if (resource == null || resource.isEmpty()) {
            throw new IllegalArgumentException("scope resource 不能为空");
        }
        if ("*".equals(resource) || "/*".equals(resource)) {
            return;
        }
        if (resource.endsWith("/*")) {
            String prefix = resource.substring(0, resource.length() - 1);
            for (AkScopeNode node : dynamic.get(scope.getDomain())) {
                if (node.getScope() != null && node.getScope().getResource() != null
                        && node.getScope().getResource().startsWith(prefix)) {
                    return;
                }
            }
            throw new IllegalArgumentException("前缀未命中板块任何接口: " + resource);
        }
        for (AkScopeNode node : dynamic.get(scope.getDomain())) {
            if (resource.equals(node.getScope() == null ? null : node.getScope().getResource())) {
                return;
            }
        }
        throw new IllegalArgumentException("resource 未命中板块上报接口: " + resource);
    }

    /** 板块动态域 (TTL 缓存): domain=app_code, 首节点为 {@code /*} 全接口 */
    private Map<String, List<AkScopeNode>> dynamicDomains() {
        long now = System.currentTimeMillis();
        if (!dynamicCache.isEmpty() && now - dynamicLoadedAt < DYNAMIC_TTL_MS) {
            return dynamicCache;
        }
        synchronized (dynamicLock) {
            if (!dynamicCache.isEmpty() && System.currentTimeMillis() - dynamicLoadedAt < DYNAMIC_TTL_MS) {
                return dynamicCache;
            }
            Map<String, List<AkScopeNode>> fresh = new LinkedHashMap<>();
            if (resourceMapper != null) {
                try {
                    for (ResourceDO r : resourceMapper.selectList(new QueryWrapper<ResourceDO>()
                            .eq("resource_type", 3).eq("status", 1).isNotNull("app_code")
                            .orderByAsc("app_code", "path", "method"))) {
                        String app = r.getAppCode();
                        List<AkScopeNode> nodes = fresh.computeIfAbsent(app, k -> {
                            List<AkScopeNode> list = new ArrayList<>();
                            AkScopeNode all = new AkScopeNode();
                            all.setName(k + " 全接口");
                            all.setScope(new AkScope(k, "CALL", "/*", null));
                            list.add(all);
                            return list;
                        });
                        AkScopeNode node = new AkScopeNode();
                        node.setName((r.getMethod() == null ? "" : r.getMethod() + " ") + r.getPath());
                        node.setScope(new AkScope(app, "CALL", r.getPath(), r.getResourceName()));
                        nodes.add(node);
                    }
                    displayNames.clear();
                    if (assetAppMapper != null) {
                        for (AssetAppDO app : assetAppMapper.selectList(null)) {
                            displayNames.put(app.getAppCode(), app.getAppName());
                        }
                    }
                    dynamicCache.clear();
                    dynamicCache.putAll(fresh);
                    dynamicLoadedAt = System.currentTimeMillis();
                } catch (RuntimeException ignore) {
                    // 表未建/DB 未起: 目录退化为静态域, 不阻断 AK 主链路
                }
            }
            return dynamicCache;
        }
    }
}
