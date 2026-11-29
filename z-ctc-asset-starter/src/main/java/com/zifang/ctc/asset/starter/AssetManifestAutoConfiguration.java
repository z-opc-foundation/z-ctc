package com.zifang.ctc.asset.starter;

import com.zifang.ctc.common.spi.asset.AssetManifestProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * 板块资产自上报 · 板块侧装配.
 *
 * <p>不配 {@code z.ctc.asset.enabled=true} 就什么都不装: 不上报。
 * 板块只需提供 {@link AssetManifestProvider} 的 bean (一个宿主 JVM 可以挂多个板块的
 * provider, aio 形态各板块各占一个 appCode), 上报时机与退避重试由本装配类接管。
 *
 * <p>上报线程由 registrar 自身监听 ApplicationReadyEvent 触发 (接口注册, 不依赖注解
 * 处理器时序)。
 */
@Configuration
@EnableConfigurationProperties(AssetManifestProperties.class)
@ConditionalOnProperty(prefix = "z.ctc.asset", name = "enabled", havingValue = "true")
public class AssetManifestAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public AssetInventoryExtractor assetInventoryExtractor(ApplicationContext applicationContext) {
        return new AssetInventoryExtractor(applicationContext);
    }

    @Bean
    @ConditionalOnMissingBean
    public AssetManifestRegistrar assetManifestRegistrar(ObjectProvider<AssetManifestProvider> providers,
                                                         AssetManifestProperties properties,
                                                         AssetInventoryExtractor extractor) {
        List<AssetManifestProvider> list = providers.orderedStream().toList();
        if (list.isEmpty()) {
            throw new IllegalStateException(
                    "z.ctc.asset.enabled=true 但宿主内没有任何 AssetManifestProvider bean —— 请板块先实现协议接口");
        }
        return new AssetManifestRegistrar(list, properties, extractor);
    }
}
