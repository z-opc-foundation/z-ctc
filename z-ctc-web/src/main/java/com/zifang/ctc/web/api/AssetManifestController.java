package com.zifang.ctc.web.api;

import com.zifang.ctc.common.spi.asset.AssetManifest;
import com.zifang.ctc.common.spi.asset.AssetManifestProtocol;
import com.zifang.ctc.common.spi.asset.AssetReportResult;
import com.zifang.ctc.core.domain.entity.AssetAppDO;
import com.zifang.ctc.core.domain.entity.AssetDataObjectDO;
import com.zifang.ctc.core.service.AssetRegistryService;
import com.zifang.ctc.web.api.annotation.NoLogin;
import com.zifang.util.core.meta.Result;
import com.zifang.util.core.meta.ResultCode;
import com.zifang.z.meta.api.annotation.BizApi;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 板块资产上报 · 标准协议端点 (4A 中心侧).
 *
 * <p>各板块把自己「有哪些菜单 / 接口 / 数据对象」上报到 4A 中心, ctc 幂等落库并
 * 自动生成权限点 (菜单 type=1 / 接口 type=3 / 数据对象 type=2), 4A 从此不用手抄板块清单。
 *
 * <p>端点:
 * <ul>
 *   <li>POST /api/ctc/asset/manifest      - 上报 (幂等, 同 appCode 覆盖; 机器对机器)</li>
 *   <li>GET  /api/ctc/asset/apps          - 板块资产台账</li>
 *   <li>GET  /api/ctc/asset/apps/{appCode}/data-objects - 某板块数据对象登记</li>
 * </ul>
 */
@RestController("assetManifestController")
@RequestMapping("/api/ctc/asset")
public class AssetManifestController {

    private final AssetRegistryService assetRegistryService;

    /** 服务间上报令牌: 未配置时上报端点一律拒绝 (fail closed) */
    @Value("${z.ctc.asset.report-token:}")
    private String reportToken;

    public AssetManifestController(AssetRegistryService assetRegistryService) {
        this.assetRegistryService = assetRegistryService;
    }

    /**
     * 板块资产上报 (机器对机器): 免登录, 但必须带上报令牌.
     */
    @PostMapping("/manifest")
    @NoLogin
    @BizApi(summary = "板块资产上报 (机器对机器, 需上报令牌)", description = "板块把菜单/接口/数据对象上报到 4A 中心 (幂等, 同 appCode 覆盖).", tags = { "z-ctc" })
    public Result<AssetReportResult> report(
            @RequestBody @BizParam(name = "manifest", type = BizField.FieldType.STRING, description = "资产上报报文", position = BizParam.Position.BODY) AssetManifest manifest,
            @RequestHeader(value = "X-Asset-Token", required = false)
            @BizParam(name = "X-Asset-Token", type = BizField.FieldType.STRING, description = "服务间上报令牌", position = BizParam.Position.HEADER) String token) {
        if (reportToken == null || reportToken.isEmpty()) {
            return Result.<AssetReportResult>fail("未配置上报令牌, 拒绝上报").code(ResultCode.REQ_REJECT.getCode());
        }
        if (!reportToken.equals(token)) {
            return Result.<AssetReportResult>fail("上报令牌无效").code(ResultCode.REQ_REJECT.getCode());
        }
        if (manifest == null || manifest.getDomainCode() == null || manifest.getDomainCode().isEmpty()) {
            return Result.<AssetReportResult>fail("domainCode 必填").code(ResultCode.PARAM_VALID_ERROR.getCode());
        }
        String version = manifest.getProtocolVersion();
        if (version == null || version.isEmpty()) {
            version = AssetManifestProtocol.PROTOCOL_VERSION;
        }
        if (!AssetManifestProtocol.PROTOCOL_VERSION.equals(version)) {
            return Result.<AssetReportResult>fail("协议版本不匹配: " + version).code(ResultCode.REQ_REJECT.getCode());
        }
        return Result.success(assetRegistryService.report(manifest));
    }

    @GetMapping("/apps")
    @BizApi(summary = "板块资产台账", description = "全部板块最近一次资产上报的台账.", tags = { "z-ctc" })
    public Result<List<AssetAppDO>> apps() {
        return Result.success(assetRegistryService.listApps());
    }

    @GetMapping("/apps/{appCode}/data-objects")
    @BizApi(summary = "板块数据对象登记", description = "某板块上报的数据对象清单 (数据权限客体).", tags = { "z-ctc" })
    public Result<List<AssetDataObjectDO>> dataObjects(
            @PathVariable("appCode") @BizParam(name = "appCode", type = BizField.FieldType.STRING, description = "应用编码", position = BizParam.Position.PATH) String appCode,
            @RequestParam(value = "includeDisabled", required = false, defaultValue = "false")
            @BizParam(name = "includeDisabled", type = BizField.FieldType.STRING, description = "是否含停用", position = BizParam.Position.QUERY) boolean includeDisabled) {
        return Result.success(assetRegistryService.listDataObjects(appCode, includeDisabled));
    }
}
