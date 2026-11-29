package com.zifang.ctc.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zifang.ctc.common.spi.asset.AssetApi;
import com.zifang.ctc.common.spi.asset.AssetDataField;
import com.zifang.ctc.common.spi.asset.AssetDataObject;
import com.zifang.ctc.common.spi.asset.AssetManifest;
import com.zifang.ctc.common.spi.asset.AssetManifestProtocol;
import com.zifang.ctc.common.spi.asset.AssetMenu;
import com.zifang.ctc.common.spi.asset.AssetReportResult;
import com.zifang.ctc.core.domain.entity.AssetAppDO;
import com.zifang.ctc.core.domain.entity.AssetDataObjectDO;
import com.zifang.ctc.core.domain.entity.MenuDO;
import com.zifang.ctc.core.domain.entity.ResourceDO;
import com.zifang.ctc.core.domain.mapper.AssetAppMapper;
import com.zifang.ctc.core.domain.mapper.AssetDataObjectMapper;
import com.zifang.ctc.core.domain.mapper.MenuMapper;
import com.zifang.ctc.core.domain.mapper.ResourceMapper;
import com.zifang.ctc.core.service.AssetRegistryService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 板块资产注册表服务实现.
 *
 * <p>幂等键: 菜单 (app_code, menu_code) / 数据对象 (app_code, object_code) /
 * 权限点 (app_code + ':type:code')。上报即全量覆盖, 本轮缺席的旧上报条目停用 (不删除,
 * 角色引用保持完整)。
 */
@Service
public class AssetRegistryServiceImpl implements AssetRegistryService {

    private static final Logger log = LogManager.getLogger(AssetRegistryServiceImpl.class);

    /** 上报生成的菜单的 source_type 标记 (与手工 CODE 种子互不侵犯) */
    private static final String MENU_SOURCE_REPORT = "REPORT";

    /** 上报生成的权限点的 description 标记 */
    private static final String RESOURCE_MARKER = "asset-report";

    private static final int TYPE_MENU = 1;
    private static final int TYPE_DATA = 2;
    private static final int TYPE_API = 3;

    private final AssetAppMapper assetAppMapper;
    private final AssetDataObjectMapper assetDataObjectMapper;
    private final MenuMapper menuMapper;
    private final ResourceMapper resourceMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AssetRegistryServiceImpl(AssetAppMapper assetAppMapper,
                                    AssetDataObjectMapper assetDataObjectMapper,
                                    MenuMapper menuMapper,
                                    ResourceMapper resourceMapper) {
        this.assetAppMapper = assetAppMapper;
        this.assetDataObjectMapper = assetDataObjectMapper;
        this.menuMapper = menuMapper;
        this.resourceMapper = resourceMapper;
    }

    @Override
    @Transactional
    public AssetReportResult report(AssetManifest manifest) {
        String appCode = manifest.getAppCode() == null || manifest.getAppCode().isEmpty()
                ? manifest.getDomainCode() : manifest.getAppCode();
        LocalDateTime now = LocalDateTime.now();
        AssetReportResult result = new AssetReportResult();
        result.setAppCode(appCode);

        syncMenuRows(appCode, manifest.getMenus(), now);
        syncDataObjectRows(appCode, manifest.getDomainCode(), manifest.getDataObjects(), now);
        // 权限点一次性全量同步: 菜单(type=1)/接口(type=3)/数据对象(type=2) 合并成一张
        // 清单再落 — 按类分次同步会让每类的「停用本轮缺席」互相清掉别的类的行
        LinkedHashMap<String, ResourceDO> desired = desiredResources(appCode,
                manifest.getMenus(), manifest.getApis(), manifest.getDataObjects());
        int[] stale = {0};
        int resources = syncResources(appCode, desired, now, stale);
        fixupMenuParentIds(appCode, manifest.getMenus());

        result.setMenus(manifest.getMenus().size());
        result.setApis(manifest.getApis().size());
        result.setDataObjects(manifest.getDataObjects().size());
        result.setResourcesUpserted(resources);
        result.setStaleDisabled(stale[0]);

        upsertAppLedger(manifest.getDomainCode(), appCode,
                manifest.getAppName() == null ? appCode : manifest.getAppName(),
                manifest.getMenus().size(), manifest.getApis().size(),
                manifest.getDataObjects().size(), now);
        log.info("[Asset] 板块资产上报落库: app={} menus={} apis={} dataObjects={} resources={} staleDisabled={}",
                appCode, manifest.getMenus().size(), manifest.getApis().size(),
                manifest.getDataObjects().size(), resources, stale[0]);
        return result;
    }

    // ---------------------------------------------------------------- 菜单行 (z_ctc_app_menu)

    private int syncMenuRows(String appCode, List<AssetMenu> menus, LocalDateTime now) {
        // 按 (app_code, menu_code) 全量加载: 上报会接管同码的手工 CODE 种子 (板块是权威来源),
        // 但停用只针对 REPORT 行 — 手工种子若板块从未上报过同码菜单则永不触碰
        Map<String, MenuDO> existing = new HashMap<>();
        for (MenuDO m : menuMapper.selectList(new QueryWrapper<MenuDO>().eq("app_code", appCode))) {
            existing.put(m.getMenuCode(), m);
        }

        Set<String> reported = new HashSet<>();
        int touched = 0;
        for (AssetMenu menu : menus) {
            if (menu == null || menu.getMenuCode() == null || menu.getMenuCode().isEmpty()) {
                continue;
            }
            reported.add(menu.getMenuCode());
            MenuDO row = existing.get(menu.getMenuCode());
            boolean insert = row == null;
            if (insert) {
                row = new MenuDO();
                row.setAppCode(appCode);
                row.setMenuCode(menu.getMenuCode());
                row.setCreatedAt(now);
            }
            row.setMenuName(menu.getMenuName() == null ? menu.getMenuCode() : menu.getMenuName());
            row.setParentCode(menu.getParentCode());
            row.setMenuType(menu.getMenuType() == null || menu.getMenuType().isEmpty()
                    ? "MENU" : menu.getMenuType());
            row.setIcon(menu.getIcon());
            row.setPath(menu.getPath());
            row.setSortOrder(menu.getSortOrder() == null ? 0 : menu.getSortOrder());
            row.setComponent(menu.getComponent());
            row.setDescription(menu.getDescription());
            row.setSourceType(MENU_SOURCE_REPORT);
            row.setStatus(1);
            row.setUpdatedAt(now);
            if (insert) {
                menuMapper.insert(row);
            } else {
                menuMapper.updateById(row);
            }
            touched++;
        }

        for (MenuDO m : existing.values()) {
            boolean wasReported = MENU_SOURCE_REPORT.equals(m.getSourceType());
            if (!reported.contains(m.getMenuCode()) && wasReported
                    && m.getStatus() != null && m.getStatus() == 1) {
                m.setStatus(0);
                m.setUpdatedAt(now);
                menuMapper.updateById(m);
                touched++;
            }
        }
        return touched;
    }

    // ---------------------------------------------------------------- 权限点公共

    /**
     * 同步权限点: upsert 本轮清单 (保持 desired 顺序) + 停用本轮缺席的旧 asset-report 行.
     */
    private int syncResources(String appCode, LinkedHashMap<String, ResourceDO> desired,
                              LocalDateTime now, int[] staleDisabledOut) {
        Map<String, ResourceDO> existing = new HashMap<>();
        for (ResourceDO r : resourceMapper.selectList(new QueryWrapper<ResourceDO>()
                .eq("app_code", appCode).eq("description", RESOURCE_MARKER))) {
            existing.put(r.getResourceCode(), r);
        }

        int touched = 0;
        for (ResourceDO want : desired.values()) {
            ResourceDO row = existing.get(want.getResourceCode());
            boolean insert = row == null;
            if (insert) {
                row = want;
                row.setCreatedAt(now);
                row.setCreatedBy("asset-report");
            } else {
                row.setResourceName(want.getResourceName());
                row.setResourceType(want.getResourceType());
                row.setParentId(want.getParentId());
                row.setPath(want.getPath());
                row.setMethod(want.getMethod());
                row.setIcon(want.getIcon());
                row.setSortOrder(want.getSortOrder());
            }
            row.setAppCode(appCode);
            row.setDescription(RESOURCE_MARKER);
            row.setStatus(1);
            row.setUpdatedAt(now);
            if (insert) {
                resourceMapper.insert(row);
            } else {
                resourceMapper.updateById(row);
            }
            touched++;
        }

        for (ResourceDO r : existing.values()) {
            if (!desired.containsKey(r.getResourceCode()) && r.getStatus() != null && r.getStatus() == 1) {
                r.setStatus(0);
                r.setUpdatedAt(now);
                resourceMapper.updateById(r);
                staleDisabledOut[0]++;
                touched++;
            }
        }
        return touched;
    }

    /**
     * 本轮上报的权限点全量清单 (插入顺序: 菜单父先子后 → 接口 → 数据对象).
     *
     * <p>权限点编码: 菜单 {@code app:menu:menuCode} / 接口 {@code app:api:METHOD path} /
     * 数据对象 {@code app:data:objectCode}。父菜单悬空或有环时按一级落 (parentId 由
     * fixupMenuParentIds 阶段修正)。
     */
    private LinkedHashMap<String, ResourceDO> desiredResources(String appCode, List<AssetMenu> menus,
                                                               List<AssetApi> apis,
                                                               List<AssetDataObject> dataObjects) {
        LinkedHashMap<String, ResourceDO> desired = new LinkedHashMap<>();
        // 菜单先父后子
        Map<String, AssetMenu> byCode = new LinkedHashMap<>();
        for (AssetMenu m : menus) {
            if (m != null && m.getMenuCode() != null && !m.getMenuCode().isEmpty()) {
                byCode.put(m.getMenuCode(), m);
            }
        }
        Set<String> resolved = new HashSet<>();
        for (int pass = 0; pass <= byCode.size() && resolved.size() < byCode.size(); pass++) {
            boolean progressed = false;
            for (AssetMenu m : byCode.values()) {
                if (resolved.contains(m.getMenuCode())) {
                    continue;
                }
                String parent = m.getParentCode();
                boolean parentReady = parent == null || parent.isEmpty()
                        || resolved.contains(parent) || !byCode.containsKey(parent);
                if (!parentReady) {
                    continue;
                }
                String code = appCode + ":menu:" + m.getMenuCode();
                ResourceDO r = new ResourceDO();
                r.setResourceCode(code);
                r.setResourceName(m.getMenuName() == null ? m.getMenuCode() : m.getMenuName());
                r.setResourceType(TYPE_MENU);
                r.setPath(m.getPath());
                r.setIcon(m.getIcon());
                r.setSortOrder(m.getSortOrder() == null ? 0 : m.getSortOrder());
                desired.put(code, r);
                resolved.add(m.getMenuCode());
                progressed = true;
            }
            if (!progressed) {
                break; // 有环或父悬空, 余下按一级落
            }
        }
        // 接口
        for (AssetApi api : apis) {
            if (api == null || api.getMethod() == null || api.getPath() == null) {
                continue;
            }
            String method = api.getMethod().toUpperCase();
            String code = appCode + ":api:" + method + " " + api.getPath();
            ResourceDO r = new ResourceDO();
            r.setResourceCode(code);
            r.setResourceName(api.getSummary() == null || api.getSummary().isEmpty()
                    ? method + " " + api.getPath() : api.getSummary());
            r.setResourceType(TYPE_API);
            r.setPath(api.getPath());
            r.setMethod(method);
            r.setSortOrder(0);
            desired.put(code, r);
        }
        // 数据对象
        for (AssetDataObject obj : dataObjects) {
            if (obj == null || obj.getObjectCode() == null || obj.getObjectCode().isEmpty()) {
                continue;
            }
            String code = appCode + ":data:" + obj.getObjectCode();
            ResourceDO r = new ResourceDO();
            r.setResourceCode(code);
            r.setResourceName(obj.getObjectName() == null ? obj.getObjectCode() : obj.getObjectName());
            r.setResourceType(TYPE_DATA);
            r.setSortOrder(0);
            desired.put(code, r);
        }
        return desired;
    }

    // ---------------------------------------------------------------- 数据对象行

    private int syncDataObjectRows(String appCode, String domainCode, List<AssetDataObject> objects,
                                   LocalDateTime now) {
        int touched = 0;
        Set<String> reported = new HashSet<>();
        for (AssetDataObject obj : objects) {
            if (obj == null || obj.getObjectCode() == null || obj.getObjectCode().isEmpty()) {
                continue;
            }
            reported.add(obj.getObjectCode());
            AssetDataObjectDO row = assetDataObjectMapper.selectByAppAndCode(appCode, obj.getObjectCode());
            boolean insert = row == null;
            if (insert) {
                row = new AssetDataObjectDO();
                row.setDomainCode(domainCode);
                row.setAppCode(appCode);
                row.setObjectCode(obj.getObjectCode());
                row.setCreatedAt(now);
            }
            row.setObjectName(obj.getObjectName() == null ? obj.getObjectCode() : obj.getObjectName());
            row.setDescription(obj.getDescription());
            row.setFieldsJson(toFieldsJson(obj.getFields()));
            row.setStatus(1);
            row.setReportedAt(now);
            row.setUpdatedAt(now);
            if (insert) {
                assetDataObjectMapper.insert(row);
            } else {
                assetDataObjectMapper.updateById(row);
            }
            touched++;
        }
        for (AssetDataObjectDO row : assetDataObjectMapper.selectByAppCode(appCode, true)) {
            if (!reported.contains(row.getObjectCode()) && row.getStatus() != null && row.getStatus() == 1) {
                row.setStatus(0);
                row.setUpdatedAt(now);
                assetDataObjectMapper.updateById(row);
                touched++;
            }
        }
        return touched;
    }

    private String toFieldsJson(List<AssetDataField> fields) {
        if (fields == null || fields.isEmpty()) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(fields);
        } catch (Exception e) {
            log.warn("[Asset] 数据对象字段序列化失败, 落空表: {}", e.getMessage());
            return "[]";
        }
    }

    // ---------------------------------------------------------------- 菜单权限点父链修正

    /**
     * 权限点落库后, 用真实 id 修正菜单权限点的 parentId (父菜单在本轮上报内的).
     */
    private void fixupMenuParentIds(String appCode, List<AssetMenu> menus) {
        Map<String, Long> idByMenuCode = new HashMap<>();
        String prefix = appCode + ":menu:";
        for (ResourceDO r : resourceMapper.selectList(new QueryWrapper<ResourceDO>()
                .eq("app_code", appCode).eq("description", RESOURCE_MARKER)
                .likeRight("resource_code", prefix))) {
            idByMenuCode.put(r.getResourceCode().substring(prefix.length()), r.getId());
        }
        for (ResourceDO r : resourceMapper.selectList(new QueryWrapper<ResourceDO>()
                .eq("app_code", appCode).eq("description", RESOURCE_MARKER)
                .likeRight("resource_code", prefix))) {
            String menuCode = r.getResourceCode().substring(prefix.length());
            AssetMenu m = findByCode(menus, menuCode);
            if (m == null) {
                continue;
            }
            String parent = m.getParentCode();
            Long wanted = (parent == null || parent.isEmpty()) ? null : idByMenuCode.get(parent);
            if (!Objects.equals(r.getParentId(), wanted)) {
                r.setParentId(wanted);
                r.setUpdatedAt(LocalDateTime.now());
                resourceMapper.updateById(r);
            }
        }
    }

    private AssetMenu findByCode(List<AssetMenu> menus, String menuCode) {
        for (AssetMenu m : menus) {
            if (m != null && menuCode.equals(m.getMenuCode())) {
                return m;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- 接口权限点

    // ---------------------------------------------------------------- 台账

    private void upsertAppLedger(String domainCode, String appCode, String appName,
                                 int menus, int apis, int dataObjects, LocalDateTime now) {
        AssetAppDO row = assetAppMapper.selectByAppCode(appCode);
        boolean insert = row == null;
        if (insert) {
            row = new AssetAppDO();
            row.setDomainCode(domainCode);
            row.setAppCode(appCode);
            row.setCreatedAt(now);
        }
        row.setDomainCode(domainCode);
        row.setAppName(appName);
        row.setProtocolVersion(AssetManifestProtocol.PROTOCOL_VERSION);
        row.setMenuCount(menus);
        row.setApiCount(apis);
        row.setDataObjectCount(dataObjects);
        row.setLastReportedAt(now);
        row.setStatus(1);
        row.setUpdatedAt(now);
        if (insert) {
            assetAppMapper.insert(row);
        } else {
            assetAppMapper.updateById(row);
        }
    }

    @Override
    public List<AssetAppDO> listApps() {
        return assetAppMapper.selectList(new QueryWrapper<AssetAppDO>().orderByAsc("app_code"));
    }

    @Override
    public List<AssetDataObjectDO> listDataObjects(String appCode, boolean includeDisabled) {
        return new ArrayList<>(assetDataObjectMapper.selectByAppCode(appCode, includeDisabled));
    }
}
