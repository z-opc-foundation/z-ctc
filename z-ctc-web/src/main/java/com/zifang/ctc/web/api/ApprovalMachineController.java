package com.zifang.ctc.web.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zifang.ctc.core.ak.AkCaller;
import com.zifang.ctc.core.approval.ApprovalEngine;
import com.zifang.ctc.core.approval.ApprovalException;
import com.zifang.ctc.core.approval.ApprovalNodeStep;
import com.zifang.ctc.core.approval.entity.ApprovalTicketDO;
import com.zifang.ctc.web.api.annotation.NoLogin;
import com.zifang.util.core.meta.Result;
import com.zifang.z.meta.api.annotation.BizApi;
import com.zifang.z.meta.api.annotation.BizField;
import com.zifang.z.meta.api.annotation.BizParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 审批机器端点 (板块经 SDK + AK 签名发起/查票, 与 SSO 的 {@code /tickets/**} 隔离)。
 *
 * <p>动机: AK 保护是「拒绝非 AK 请求」, UI 用户走的 SSO 端点不能挂 protect-paths,
 * 故机器变体单独开 {@code /api/ctc/v1/approval/machine/**}, 由宿主
 * {@code ctc.ak.protect-paths} 挂 AK 过滤器; 身份 (租户/操作人) 由
 * {@code TrustedCallerRequest} 覆盖为 AK 绑定值, 经 {@link AkCallerResolver} 读取。</p>
 *
 * <p>端点:
 * <ul>
 *   <li>POST /api/ctc/v1/approval/machine/apply — 开票 (templateCode + 节点快照必填)</li>
 *   <li>GET  /api/ctc/v1/approval/machine/detail?id= — 票状态查询 (按票 UUID)</li>
 * </ul>
 */
@RestController("approvalMachineController")
@RequestMapping("/api/ctc/v1/approval/machine")
public class ApprovalMachineController {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final ApprovalEngine engine;
    private final AkCallerResolver callerResolver;

    public ApprovalMachineController(ApprovalEngine engine, AkCallerResolver callerResolver) {
        this.engine = engine;
        this.callerResolver = callerResolver;
    }

    @PostMapping("/apply")
    @NoLogin
    @BizApi(summary = "机器开票", description = "板块 AK 签名发起审批; templateCode+节点快照必填. "
            + "POST /api/ctc/v1/approval/machine/apply", tags = { "z-ctc" })
    public Result<Map<String, Object>> apply(
            @RequestBody @BizParam(name = "body", type = BizField.FieldType.JSON,
                    description = "", position = BizParam.Position.BODY) MachineApply body,
            jakarta.servlet.http.HttpServletRequest request) {
        try {
            AkCaller caller = callerResolver.resolve(request);
            ApprovalTicketDO saved = engine.apply(caller.getTenantCode(), caller.getActorId(), caller.getActorName(),
                    body == null ? null : body.getTemplateCode(),
                    body == null ? null : body.getBizType(),
                    body == null ? null : body.getBizRef(),
                    body == null ? null : body.getBizName(),
                    body == null ? null : body.getBizRole(),
                    body == null ? null : body.getTitle(),
                    body == null ? null : body.getReason(),
                    null,
                    body == null ? null : parseSteps(body.getSteps()));
            return Result.success(ticketView(saved));
        } catch (ApprovalException ex) {
            return Result.<Map<String, Object>>fail(ex.getMessage()).code(ex.getCode());
        }
    }

    @GetMapping("/detail")
    @NoLogin
    @BizApi(summary = "机器查票", description = "按票 UUID 查状态. GET /api/ctc/v1/approval/machine/detail?id=", tags = { "z-ctc" })
    public Result<Map<String, Object>> detail(
            @RequestParam("id")
            @BizParam(name = "id", type = BizField.FieldType.STRING, description = "票 UUID", position = BizParam.Position.QUERY) String id,
            jakarta.servlet.http.HttpServletRequest request) {
        try {
            AkCaller caller = callerResolver.resolve(request);
            return Result.success(ticketView(engine.requireTicket(caller.getTenantCode(), id)));
        } catch (ApprovalException ex) {
            return Result.<Map<String, Object>>fail(ex.getMessage()).code(ex.getCode());
        }
    }

    private List<ApprovalNodeStep> parseSteps(Object raw) {
        if (raw == null) {
            return new ArrayList<>();
        }
        return JSON.convertValue(raw,
                JSON.getTypeFactory().constructCollectionType(List.class, ApprovalNodeStep.class));
    }

    private Map<String, Object> ticketView(ApprovalTicketDO row) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", row.getId());
        out.put("code", row.getCode());
        out.put("status", row.getStatus());
        out.put("currentNode", row.getCurrentNode());
        out.put("currentApproverName", row.getCurrentApproverName());
        out.put("bizRef", row.getBizRef());
        out.put("finishedAt", row.getFinishedAt() == null ? null : row.getFinishedAt().toEpochMilli());
        return out;
    }

    /** 机器开票入参 (camelCase; 步骤快照 {name, mode, approverIds, approverNames})。 */
    @com.fasterxml.jackson.databind.annotation.JsonNaming(
            com.fasterxml.jackson.databind.PropertyNamingStrategies.LowerCamelCaseStrategy.class)
    public static class MachineApply {
        private String templateCode;
        private String bizType;
        private String bizRef;
        private String bizName;
        private String bizRole;
        private String title;
        private String reason;
        private Object steps;

        public String getTemplateCode() { return templateCode; }
        public void setTemplateCode(String templateCode) { this.templateCode = templateCode; }
        public String getBizType() { return bizType; }
        public void setBizType(String bizType) { this.bizType = bizType; }
        public String getBizRef() { return bizRef; }
        public void setBizRef(String bizRef) { this.bizRef = bizRef; }
        public String getBizName() { return bizName; }
        public void setBizName(String bizName) { this.bizName = bizName; }
        public String getBizRole() { return bizRole; }
        public void setBizRole(String bizRole) { this.bizRole = bizRole; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public Object getSteps() { return steps; }
        public void setSteps(Object steps) { this.steps = steps; }
    }
}
