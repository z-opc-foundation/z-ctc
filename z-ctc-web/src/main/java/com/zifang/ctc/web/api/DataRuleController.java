package com.zifang.ctc.web.api;

import com.zifang.ctc.core.domain.entity.DataRuleDO;
import com.zifang.util.core.lang.StringUtil;
import com.zifang.ctc.core.service.DataRuleService;
import com.zifang.ctc.web.api.annotation.NoLogin;
import com.zifang.util.core.meta.Result;
import com.zifang.util.core.meta.ResultCode;
import com.zifang.z.meta.api.annotation.BizApi;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 数据权限规则端点 (4A 存规则, 板块自行求值).
 *
 * <p>端点:
 * <ul>
 *   <li>POST /api/ctc/v1/data-rules/save - 保存规则 (幂等 upsert, SSO 登录态)</li>
 *   <li>POST /api/ctc/v1/data-rules/list - 规则查询 (SSO 登录态)</li>
 *   <li>GET  /api/ctc/v1/data-rules/for  - 下发: 某板块某用户的生效规则
 *       (机器对机器: AK 保护 — AkAccessFilter 挂 ctc.ak.protect-paths 后验签放行,
 *       绑板块 AK 的 scope 域即其 appCode)</li>
 * </ul>
 */
@RestController("dataRuleController")
@RequestMapping("/api/ctc/v1/data-rules")
public class DataRuleController {

    private final DataRuleService dataRuleService;

    public DataRuleController(DataRuleService dataRuleService) {
        this.dataRuleService = dataRuleService;
    }

    @PostMapping("/save")
    @BizApi(summary = "保存数据权限规则 (幂等)", description = "app×object×user 唯一; 客体须已登记; 4A 只存规则不求值.", tags = { "z-ctc" })
    public Result<DataRuleDO> save(
            @RequestBody @BizParam(name = "rule", type = BizField.FieldType.STRING, description = "规则", position = BizParam.Position.BODY) DataRuleDO rule,
            @RequestHeader(value = "X-User-Id", required = false)
            @BizParam(name = "X-User-Id", type = BizField.FieldType.STRING, description = "授权人账号 id", position = BizParam.Position.HEADER) String grantedBy) {
        try {
            return Result.success(dataRuleService.save(rule, grantedBy, null));
        } catch (IllegalArgumentException ex) {
            return Result.<DataRuleDO>fail(ex.getMessage()).code(ResultCode.PARAM_VALID_ERROR.getCode());
        }
    }

    @PostMapping("/list")
    @BizApi(summary = "数据权限规则查询", description = "appCode/objectCode/userId/status 可空过滤.", tags = { "z-ctc" })
    public Result<List<DataRuleDO>> list(
            @RequestBody(required = false)
            @BizParam(name = "query", type = BizField.FieldType.STRING, description = "查询条件", position = BizParam.Position.BODY) DataRuleDO query) {
        return Result.success(dataRuleService.list(
                query == null ? null : query.getAppCode(),
                query == null ? null : query.getObjectCode(),
                query == null ? null : query.getUserId(),
                query == null ? null : query.getStatus()));
    }

    /**
     * 下发端点 (机器对机器): AK 过滤器验签放行后到达, 身份头已被覆盖为 AK 绑定值。
     * X-AK-App-Code 由过滤器以 request attribute 注入 (AK 绑定的板块编码),
     * 不得借他人 AK 读别板块规则。
     */
    @GetMapping("/for")
    @NoLogin
    @BizApi(summary = "下发某板块某用户的生效规则", description = "机器对机器 (AK 保护); 板块取规则后自行求值.", tags = { "z-ctc" })
    public Result<List<DataRuleDO>> forUser(
            @RequestParam("appCode")
            @BizParam(name = "appCode", type = BizField.FieldType.STRING, description = "板块应用编码", position = BizParam.Position.QUERY) String appCode,
            @RequestParam("userId")
            @BizParam(name = "userId", type = BizField.FieldType.STRING, description = "用户标识", position = BizParam.Position.QUERY) String userId,
            @RequestParam(value = "objectCode", required = false)
            @BizParam(name = "objectCode", type = BizField.FieldType.STRING, description = "数据对象编码 (可选)", position = BizParam.Position.QUERY) String objectCode,
            jakarta.servlet.http.HttpServletRequest request) {
        Object appAttr = request.getAttribute("X-AK-App-Code");
        String akAppCode = appAttr == null ? null : String.valueOf(appAttr);
        if (akAppCode != null && !akAppCode.trim().isEmpty()
                && !akAppCode.trim().equals(StringUtil.trimToEmpty(appCode))) {
            return Result.<List<DataRuleDO>>fail("AK 归属板块 " + akAppCode.trim()
                    + " 无权读取板块 " + appCode + " 的数据规则").code(51305);
        }
        try {
            return Result.success(dataRuleService.forUser(appCode, userId, objectCode));
        } catch (IllegalArgumentException ex) {
            return Result.<List<DataRuleDO>>fail(ex.getMessage()).code(ResultCode.PARAM_VALID_ERROR.getCode());
        }
    }
}
