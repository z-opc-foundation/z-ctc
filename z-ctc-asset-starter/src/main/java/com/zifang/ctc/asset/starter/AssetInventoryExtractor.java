package com.zifang.ctc.asset.starter;

import com.zifang.ctc.common.spi.asset.AssetApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationContext;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 接口清单自动发现器: 从宿主 Spring MVC 的 {@link RequestMappingHandlerMapping}
 * 抓出 (路径, HTTP 方法, 说明), 按板块声明的 {@code apiPrefixes} 过滤。
 *
 * <p>说明取 HandlerMethod 上的 {@code @BizApi(summary=...)} (z-meta 注解), 没有则留空;
 * 多 MVC 配置的宿主 (aio) 里可能有多个 RequestMappingHandlerMapping,
 * 取 handler 方法最多的那个 (即 DispatcherServlet 实际用的主表)。
 */
public class AssetInventoryExtractor {

    private static final Logger log = LoggerFactory.getLogger(AssetInventoryExtractor.class);

    /** ctc 自身的管理端点不被各板块重复上报 */
    private static final List<String> EXCLUDED_PREFIXES = List.of(
            "/api/ctc/site-init", "/api/ctc/asset", "/error");

    private final ApplicationContext applicationContext;
    private volatile List<AssetApi> cache;

    public AssetInventoryExtractor(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    /**
     * 按前缀抓接口清单 (结果按 path+method 排序去重, 幂等上报报文稳定).
     */
    public List<AssetApi> extract(List<String> prefixes) {
        if (prefixes == null || prefixes.isEmpty()) {
            return new ArrayList<>();
        }
        List<AssetApi> all = inventory();
        Map<String, AssetApi> picked = new LinkedHashMap<>();
        for (AssetApi api : all) {
            for (String prefix : prefixes) {
                String p = prefix.endsWith("/") ? prefix.substring(0, prefix.length() - 1) : prefix;
                if (api.getPath() != null && (api.getPath().equals(p) || api.getPath().startsWith(p + "/")
                        || api.getPath().startsWith(p + "?"))) {
                    picked.putIfAbsent(api.getMethod() + " " + api.getPath(), api);
                    break;
                }
            }
        }
        return new ArrayList<>(picked.values());
    }

    private List<AssetApi> inventory() {
        List<AssetApi> cached = cache;
        if (cached != null) {
            return cached;
        }
        RequestMappingHandlerMapping mapping = pickMainMapping();
        if (mapping == null) {
            log.warn("[Asset] 宿主内没有 RequestMappingHandlerMapping, 接口清单为空");
            cache = new ArrayList<>();
            return cache;
        }
        List<AssetApi> apis = new ArrayList<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : mapping.getHandlerMethods().entrySet()) {
            RequestMappingInfo info = entry.getKey();
            HandlerMethod hm = entry.getValue();
            List<String> patterns = patternStrings(info);
            List<String> methods = requestMethods(info);
            String summary = bizApiSummary(hm);
            String tag = hm.getBeanType() == null ? null : hm.getBeanType().getSimpleName();
            for (String pattern : patterns) {
                if (isExcluded(pattern)) {
                    continue;
                }
                if (methods.isEmpty()) {
                    apis.add(new AssetApi(null, pattern, summary, tag));
                } else {
                    for (String m : methods) {
                        apis.add(new AssetApi(m, pattern, summary, tag));
                    }
                }
            }
        }
        apis.sort((a, b) -> (a.getPath() + a.getMethod()).compareTo(b.getPath() + b.getMethod()));
        cache = apis;
        return apis;
    }

    /** 多 MVC 宿主取 handler 方法最多的主表 */
    private RequestMappingHandlerMapping pickMainMapping() {
        ObjectProvider<RequestMappingHandlerMapping> provider =
                applicationContext.getBeanProvider(RequestMappingHandlerMapping.class);
        RequestMappingHandlerMapping best = null;
        int bestSize = -1;
        for (RequestMappingHandlerMapping m : provider.orderedStream().toList()) {
            int size = m.getHandlerMethods().size();
            if (size > bestSize) {
                best = m;
                bestSize = size;
            }
        }
        return best;
    }

    private static List<String> patternStrings(RequestMappingInfo info) {
        try {
            if (info.getPathPatternsCondition() != null) {
                List<String> out = new ArrayList<>();
                info.getPathPatternsCondition().getPatterns().forEach(p -> out.add(p.getPatternString()));
                return out;
            }
        } catch (Throwable ignored) {
            // 旧 API 兜底
        }
        try {
            if (info.getPatternsCondition() != null) {
                return List.copyOf(info.getPatternsCondition().getPatterns());
            }
        } catch (Throwable ignored) {
            // 都没有 → 无路径映射
        }
        return List.of();
    }

    private static List<String> requestMethods(RequestMappingInfo info) {
        List<String> out = new ArrayList<>();
        if (info.getMethodsCondition() != null) {
            info.getMethodsCondition().getMethods().forEach(m -> out.add(m.name()));
        }
        return out;
    }

    private static String bizApiSummary(HandlerMethod hm) {
        try {
            for (java.lang.annotation.Annotation ann : hm.getMethod().getAnnotations()) {
                if (ann.annotationType().getName().equals("com.zifang.z.meta.api.annotation.BizApi")) {
                    return invokeSummary(ann);
                }
            }
        } catch (Throwable ignored) {
            // 没挂注解就算了
        }
        return null;
    }

    private static String invokeSummary(Object bizApiAnnotation) {
        try {
            Object v = bizApiAnnotation.getClass().getMethod("summary").invoke(bizApiAnnotation);
            return v == null ? null : v.toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isExcluded(String pattern) {
        String p = pattern.split("\\?")[0];
        for (String ex : EXCLUDED_PREFIXES) {
            if (p.equals(ex) || p.startsWith(ex + "/")) {
                return true;
            }
        }
        return p.equals("/error") || p.startsWith("/webjars") || p.startsWith("/v3/api-docs");
    }
}
