package com.zifang.ctc.asset.starter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zifang.ctc.common.spi.asset.AssetApi;
import com.zifang.ctc.common.spi.asset.AssetManifest;
import com.zifang.ctc.common.spi.asset.AssetManifestProtocol;
import com.zifang.ctc.common.spi.asset.AssetManifestProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 板块资产上报器: 启动后把宿主内各板块的资产清单上报到 4A 中心.
 *
 * <p>一个宿主 JVM 可同时挂多个板块的 provider (aio 形态), 每个 provider 按 appCode
 * 各上报一份报文 (4A 侧幂等覆盖)。接口清单按 provider 声明的前缀从宿主 MVC 自动发现。
 *
 * <p>触发时机: 本类直接实现 {@link ApplicationListener} 监听 {@link ApplicationReadyEvent}
 * —— 走接口而非 {@code @EventListener} 注解, 宿主在容器创建期即按接口注册监听,
 * 不依赖注解处理器时序 (与 z-ext ExtConsoleRegistrar 同一套路, aio 实测可靠)。
 *
 * <p>退避重试: 板块与 4A 不保证同时起来, ctc 晚起时首次上报必然连接被拒; 不重试会让
 * 本板块的资产账永远缺席。故按 5s/15s/30s/60s 退避重试, 全部成功即停, 容器关闭即止。
 */
public class AssetManifestRegistrar implements ApplicationListener<ApplicationReadyEvent> {

    private static final Logger log = LoggerFactory.getLogger(AssetManifestRegistrar.class);

    /** 退避重试间隔 (毫秒) */
    private static final long[] BACKOFF_MS = {5_000L, 15_000L, 30_000L, 60_000L};

    private final List<AssetManifestProvider> providers;
    private final AssetManifestProperties properties;
    private final AssetInventoryExtractor extractor;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private volatile boolean stopped = false;

    public AssetManifestRegistrar(List<AssetManifestProvider> providers,
                                  AssetManifestProperties properties,
                                  AssetInventoryExtractor extractor) {
        this.providers = providers;
        this.properties = properties;
        this.extractor = extractor;
    }

    /** 停止重试 (容器关闭时调用) */
    public void stop() {
        stopped = true;
    }

    /**
     * 把所有板块各上报一次; 有任一板块失败返回 false (触发整轮退避重试).
     */
    public boolean reportOnce() {
        if (providers == null || providers.isEmpty()) {
            log.warn("[Asset] 宿主内没有任何 AssetManifestProvider, 跳过上报");
            return true;
        }
        String ctcBaseUrl = trimTrailingSlash(properties.getCtcBaseUrl());
        if (ctcBaseUrl == null || ctcBaseUrl.isEmpty()) {
            log.warn("[Asset] 未配置 z.ctc.asset.ctc-base-url, 跳过上报");
            return false;
        }
        boolean allOk = true;
        for (AssetManifestProvider provider : providers) {
            if (!reportProvider(ctcBaseUrl, provider)) {
                allOk = false;
            }
        }
        return allOk;
    }

    private boolean reportProvider(String ctcBaseUrl, AssetManifestProvider provider) {
        AssetManifest manifest = new AssetManifest();
        manifest.setProtocolVersion(AssetManifestProtocol.PROTOCOL_VERSION);
        manifest.setDomainCode(provider.domainCode());
        manifest.setAppCode(provider.appCode());
        manifest.setAppName(provider.appName());
        manifest.setMenus(provider.menus());
        manifest.setDataObjects(provider.dataObjects());
        List<AssetApi> apis = extractor.extract(provider.apiPrefixes());
        apis.addAll(provider.extraApis());
        manifest.setApis(apis);

        try {
            byte[] body = objectMapper.writeValueAsBytes(manifest);
            HttpURLConnection conn = (HttpURLConnection) new URL(ctcBaseUrl + "/api/ctc/asset/manifest").openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(3000);
            conn.setReadTimeout(10000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json;charset=UTF-8");
            if (properties.getReportToken() != null && !properties.getReportToken().isEmpty()) {
                conn.setRequestProperty(AssetManifestProtocol.TOKEN_HEADER, properties.getReportToken());
            }
            try (OutputStream out = conn.getOutputStream()) {
                out.write(body);
            }
            int code = conn.getResponseCode();
            String respMsg = readErrorBody(conn, code);
            conn.disconnect();
            if (code >= 200 && code < 300) {
                log.info("[Asset] 资产上报成功: app={} menus={} apis={} dataObjects={}",
                        provider.appCode(), manifest.getMenus().size(), manifest.getApis().size(),
                        manifest.getDataObjects().size());
                return true;
            }
            log.warn("[Asset] 资产上报失败: app={} HTTP {} {}", provider.appCode(), code, respMsg);
            return false;
        } catch (Exception e) {
            log.warn("[Asset] 资产上报异常: app={} err={}", provider.appCode(), e.getMessage());
            return false;
        }
    }

    private static String readErrorBody(HttpURLConnection conn, int code) {
        try {
            InputStream is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            if (is == null) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                char[] buf = new char[512];
                int n;
                while ((n = br.read(buf)) > 0 && sb.length() < 512) {
                    sb.append(buf, 0, n);
                }
            }
            return sb.toString().trim();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 退避重试上报 (守护线程; 全部成功即退出). 应用就绪后触发 (ApplicationReadyEvent),
     * 保证 MVC 主表已就绪、接口清单抓得全.
     */
    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        startWithRetry();
    }

    public void startWithRetry() {
        String name = (providers != null && providers.size() == 1)
                ? "asset-registrar-" + providers.get(0).appCode()
                : "asset-registrar";
        Thread t = new Thread(() -> {
            try {
                int attempt = 0;
                while (!stopped) {
                    boolean ok = reportOnce();
                    if (ok) {
                        return;
                    }
                    long wait = BACKOFF_MS[Math.min(attempt, BACKOFF_MS.length - 1)];
                    attempt++;
                    try {
                        Thread.sleep(wait);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            } catch (Throwable e) {
                // 上报线程绝不允许无声暴毙: 任何异常都落日志 (接口自动发现等任何一环出错都不吞)
                log.error("[Asset] 资产上报线程异常退出: app={} err={}",
                        providers == null ? "?" : providers.get(0).appCode(), e.getMessage(), e);
            }
        }, name);
        t.setDaemon(true);
        t.start();
    }

    private static String trimTrailingSlash(String s) {
        if (s == null) {
            return null;
        }
        String v = s.trim();
        while (v.endsWith("/")) {
            v = v.substring(0, v.length() - 1);
        }
        return v;
    }
}
