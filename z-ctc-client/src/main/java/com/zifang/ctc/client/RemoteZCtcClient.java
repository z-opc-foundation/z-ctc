package com.zifang.ctc.client;

import com.zifang.ctc.client.model.ZCtcResource;
import com.zifang.ctc.client.model.ZCtcDataRule;
import com.zifang.ctc.client.model.ZCtcUserGrant;
import com.zifang.util.json.JsonUtil;
import com.zifang.util.json.define.TypeReference;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 远端 HTTP 实现（同 bench-client / msg-client / evolution-client 风格：HttpURLConnection，零额外 HTTP 依赖）。
 *
 * <p>4A 中心所有端点都回 {@code Result{success, data, code, message}} 信封，
 * 这里统一取 {@code data}；{@code success=false} 或 HTTP 非 2xx 一律抛
 * {@link ZCtcClientException}，让消费方的错误处理只有一个形状。
 */
public class RemoteZCtcClient implements ZCtcClient {

    private final String baseUrl;
    private final int connectTimeoutMs = 5000;
    private final int readTimeoutMs = 30000;

    public RemoteZCtcClient(String baseUrl) {
        this.baseUrl = baseUrl != null ? baseUrl.replaceAll("/+$", "") : "";
    }

    @Override
    public List<ZCtcResource> listAllResources(String token) {
        return list("/api/ctc/authz/resources/list", token);
    }

    @Override
    public List<ZCtcResource> listUserPermissions(String token, Long userId) {
        return list("/api/ctc/authz/users/permissions?userId=" + userId, token);
    }

    @Override
    public List<ZCtcUserGrant> listUserGrants(String token, Long userId) {
        Object data = call("GET", "/api/ctc/authz/users/grants?userId=" + userId, token, null, null);
        if (data == null) {
            return Collections.emptyList();
        }
        List<ZCtcUserGrant> list = JsonUtil.fromJson(JsonUtil.toJson(data),
                new TypeReference<List<ZCtcUserGrant>>() {});
        return list == null ? Collections.<ZCtcUserGrant>emptyList() : list;
    }

    @Override
    public void grantUserResource(String token, Long userId, Long resourceId, String grantedBy) {
        Map<String, String> headers = grantedBy == null || grantedBy.trim().isEmpty()
                ? null
                : Collections.singletonMap("X-User-Id", grantedBy.trim());
        call("POST", "/api/ctc/authz/users/grant-resource?userId=" + userId + "&resourceId=" + resourceId,
                token, headers, null);
    }

    @Override
    public void revokeUserResource(String token, Long userId, Long resourceId) {
        call("DELETE", "/api/ctc/authz/users/revoke-resource?userId=" + userId + "&resourceId=" + resourceId,
                token, null, null);
    }

    @Override
    public List<ZCtcDataRule> listDataRules(String token, String appCode, String objectCode, String userId) {
        StringBuilder path = new StringBuilder("/api/ctc/v1/data-rules/list");
        Object data = call("POST", path.toString(), token, null,
                "{\"appCode\":" + JsonUtil.toJson(appCode == null ? "" : appCode)
                        + ",\"objectCode\":" + JsonUtil.toJson(objectCode == null ? "" : objectCode)
                        + ",\"userId\":" + JsonUtil.toJson(userId == null ? "" : userId) + "}");
        return toDataRules(data);
    }

    @Override
    public List<ZCtcDataRule> fetchUserDataRules(String akCode, String hmacKey,
                                                 String appCode, String userId, String objectCode) {
        StringBuilder path = new StringBuilder("/api/ctc/v1/data-rules/for?appCode=")
                .append(urlEncode(appCode)).append("&userId=").append(urlEncode(userId));
        if (objectCode != null && !objectCode.trim().isEmpty()) {
            path.append("&objectCode=").append(urlEncode(objectCode));
        }
        Map<String, String> headers;
        if (hmacKey != null && !hmacKey.trim().isEmpty()) {
            long ts = System.currentTimeMillis();
            String method = "GET";
            String toSign = akCode + "\n" + ts + "\n" + method + "\n" + path.toString();
            headers = new java.util.LinkedHashMap<>();
            headers.put("X-AK", akCode);
            headers.put("X-Timestamp", String.valueOf(ts));
            headers.put("X-Signature", hmacSha256Hex(hmacKey, toSign));
        } else {
            headers = Collections.singletonMap("X-AK", akCode);
        }
        Object data = call("GET", path.toString(), null, headers, null);
        return toDataRules(data);
    }

    private static List<ZCtcDataRule> toDataRules(Object data) {
        if (data == null) {
            return Collections.emptyList();
        }
        List<ZCtcDataRule> list = JsonUtil.fromJson(JsonUtil.toJson(data),
                new TypeReference<List<ZCtcDataRule>>() {});
        return list == null ? Collections.<ZCtcDataRule>emptyList() : list;
    }

    private static String urlEncode(String value) {
        try {
            return java.net.URLEncoder.encode(value == null ? "" : value, "UTF-8");
        } catch (Exception e) {
            return value == null ? "" : value;
        }
    }

    private static String hmacSha256Hex(String key, String payload) {
        try {
            javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
            mac.init(new javax.crypto.spec.SecretKeySpec(key.getBytes("UTF-8"), "HmacSHA256"));
            byte[] out = mac.doFinal(payload.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(out.length * 2);
            for (byte b : out) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new ZCtcClientException("HmacSHA256 不可用", e);
        }
    }

    @Override
    public java.util.Map<String, Object> applyApproval(String token, String templateCode, String bizType,
                                                       String bizRef, String bizName, String bizRole,
                                                       String title, String reason,
                                                       java.util.List<String> resourceCodes,
                                                       java.util.List<java.util.Map<String, Object>> steps) {
        StringBuilder body = new StringBuilder("{");
        body.append("\"templateCode\":").append(JsonUtil.toJson(templateCode));
        body.append(",\"bizType\":").append(JsonUtil.toJson(bizType));
        body.append(",\"bizRef\":").append(JsonUtil.toJson(bizRef));
        body.append(",\"bizName\":").append(JsonUtil.toJson(bizName));
        body.append(",\"bizRole\":").append(JsonUtil.toJson(bizRole));
        body.append(",\"title\":").append(JsonUtil.toJson(title));
        body.append(",\"reason\":").append(JsonUtil.toJson(reason));
        body.append(",\"resourceCodes\":").append(JsonUtil.toJson(resourceCodes == null ? new java.util.ArrayList<>() : resourceCodes));
        body.append(",\"steps\":").append(JsonUtil.toJson(steps == null ? new java.util.ArrayList<>() : steps));
        body.append("}");
        Object data = call("POST", "/api/ctc/v1/approval/tickets/apply", token, null, body.toString());
        return data == null ? new java.util.LinkedHashMap<>() : (java.util.Map<String, Object>) JsonUtil.fromJson(
                JsonUtil.toJson(data), new TypeReference<java.util.Map<String, Object>>() {});
    }

    @Override
    public java.util.Map<String, Object> approvalTicketDetail(String token, String idOrCode) {
        Object data = call("GET", "/api/ctc/v1/approval/tickets/detail?id=" + urlEncode(idOrCode), token, null, null);
        return data == null ? new java.util.LinkedHashMap<>() : (java.util.Map<String, Object>) JsonUtil.fromJson(
                JsonUtil.toJson(data), new TypeReference<java.util.Map<String, Object>>() {});
    }

    @Override
    public java.util.Map<String, Object> actApproval(String token, Long ticketId, boolean approve, String comment) {
        String body = "{\"id\":" + ticketId + ",\"approve\":" + approve
                + ",\"comment\":" + JsonUtil.toJson(comment == null ? "" : comment) + "}";
        Object data = call("POST", "/api/ctc/v1/approval/tickets/act", token, null, body);
        return data == null ? new java.util.LinkedHashMap<>() : (java.util.Map<String, Object>) JsonUtil.fromJson(
                JsonUtil.toJson(data), new TypeReference<java.util.Map<String, Object>>() {});
    }

    @Override
    public java.util.List<java.util.Map<String, Object>> approvalTickets(String token, String bizType,
                                                                         String bizRef, String status,
                                                                         int pageNum, int pageSize) {
        StringBuilder body = new StringBuilder("{");
        body.append("\"view\":\"all\"");
        body.append(",\"status\":").append(JsonUtil.toJson(status == null ? "" : status));
        body.append(",\"keyword\":").append(JsonUtil.toJson(bizType == null ? "" : bizType
                + (bizRef == null || bizRef.trim().isEmpty() ? "" : " " + bizRef)));
        body.append(",\"current\":").append(Math.max(1, pageNum));
        body.append(",\"size\":").append(Math.max(1, Math.min(pageSize, 100)));
        body.append("}");
        Object data = call("POST", "/api/ctc/v1/approval/tickets/page", token, null, body.toString());
        if (data == null) {
            return new java.util.ArrayList<>();
        }
        return JsonUtil.fromJson(JsonUtil.toJson(data), new TypeReference<java.util.List<java.util.Map<String, Object>>>() {});
    }

    @Override
    public java.util.Map<String, Object> applyApprovalMachine(String akCode, String hmacKey,
                                                              java.util.Map<String, Object> applyRequest) {
        String path = "/api/ctc/v1/approval/machine/apply";
        Map<String, String> headers = akSignedHeaders(akCode, hmacKey, "POST", path);
        StringBuilder body = new StringBuilder("{");
        body.append("\"templateCode\":").append(JsonUtil.toJson(str(applyRequest, "templateCode")));
        body.append(",\"bizType\":").append(JsonUtil.toJson(str(applyRequest, "bizType")));
        body.append(",\"bizRef\":").append(JsonUtil.toJson(str(applyRequest, "bizRef")));
        body.append(",\"bizName\":").append(JsonUtil.toJson(str(applyRequest, "bizName")));
        body.append(",\"bizRole\":").append(JsonUtil.toJson(str(applyRequest, "bizRole")));
        body.append(",\"title\":").append(JsonUtil.toJson(str(applyRequest, "title")));
        body.append(",\"reason\":").append(JsonUtil.toJson(str(applyRequest, "reason")));
        body.append(",\"steps\":").append(JsonUtil.toJson(
                applyRequest == null || applyRequest.get("steps") == null
                        ? new java.util.ArrayList<>() : applyRequest.get("steps")));
        body.append("}");
        Object data = call("POST", path, null, headers, body.toString());
        return data == null ? new java.util.LinkedHashMap<>() : (java.util.Map<String, Object>) JsonUtil.fromJson(
                JsonUtil.toJson(data), new TypeReference<java.util.Map<String, Object>>() {});
    }

    @Override
    public java.util.Map<String, Object> approvalTicketDetailMachine(String akCode, String hmacKey, String ticketId) {
        String path = "/api/ctc/v1/approval/machine/detail?id=" + urlEncode(ticketId);
        Map<String, String> headers = akSignedHeaders(akCode, hmacKey, "GET", path);
        Object data = call("GET", path, null, headers, null);
        return data == null ? new java.util.LinkedHashMap<>() : (java.util.Map<String, Object>) JsonUtil.fromJson(
                JsonUtil.toJson(data), new TypeReference<java.util.Map<String, Object>>() {});
    }

    /** AK 机器头: hmacKey 非空自动加签 (签名串 = akCode\n+ts\n+METHOD\n+URI含query, 与服务端过滤器对齐)。 */
    private static Map<String, String> akSignedHeaders(String akCode, String hmacKey,
                                                       String method, String pathWithQuery) {
        if (hmacKey == null || hmacKey.trim().isEmpty()) {
            return Collections.singletonMap("X-AK", akCode);
        }
        long ts = System.currentTimeMillis();
        String toSign = akCode + "\n" + ts + "\n" + method + "\n" + pathWithQuery;
        Map<String, String> headers = new java.util.LinkedHashMap<>();
        headers.put("X-AK", akCode);
        headers.put("X-Timestamp", String.valueOf(ts));
        headers.put("X-Signature", hmacSha256Hex(hmacKey, toSign));
        return headers;
    }

    private static String str(java.util.Map<String, Object> body, String key) {
        if (body == null) {
            return null;
        }
        Object value = body.get(key);
        return value == null ? null : String.valueOf(value);
    }

    // ========== HTTP 工具 ==========

    private List<ZCtcResource> list(String path, String token) {
        Object data = call("GET", path, token, null, null);
        if (data == null) {
            return Collections.emptyList();
        }
        List<ZCtcResource> list = JsonUtil.fromJson(JsonUtil.toJson(data),
                new TypeReference<List<ZCtcResource>>() {});
        return list == null ? Collections.<ZCtcResource>emptyList() : list;
    }

    private Object call(String method, String path, String token, Map<String, String> headers,
                        String body) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(baseUrl + path);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(connectTimeoutMs);
            conn.setReadTimeout(readTimeoutMs);
            conn.setRequestProperty("Accept", "application/json");
            if (token != null && !token.trim().isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + token.trim());
            }
            if (headers != null) {
                for (Map.Entry<String, String> e : headers.entrySet()) {
                    conn.setRequestProperty(e.getKey(), e.getValue());
                }
            }
            if (body != null) {
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json");
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.getBytes("UTF-8"));
                }
            }

            int code = conn.getResponseCode();
            // authz 域一律非 2xx 即抛：401 在这里是「调用方 token 没传对」，
            // 静默返空列表会表现成「该用户一个权限都没有」，比报错难查得多。
            if (code < 200 || code >= 300) {
                String detail = read(conn.getErrorStream());
                throw new ZCtcClientException("z-ctc " + method + " " + path + " 失败: HTTP " + code
                        + (detail == null || detail.trim().isEmpty() ? "" : " — " + trim(detail)));
            }
            return unwrapData(read(conn.getInputStream()), method + " " + path);
        } catch (ZCtcClientException e) {
            throw e;
        } catch (Exception e) {
            throw new ZCtcClientException("z-ctc " + method + " " + path + " 调用异常", e);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    /**
     * 拆 {@code Result{success,data,code,message}} 信封取 data。
     * data 是嵌套结构，必须先 toPlainValue 摊平 —— 解析器直接吐的
     * {@code JsonObject} 强转 POJO 会丢内容（历史上踩过：转成 String 再
     * fromJson 是唯一稳的写法）。
     */
    private Object unwrapData(String json, String where) {
        if (json == null || json.trim().isEmpty()) {
            return null;
        }
        Map<String, Object> envelope = JsonUtil.fromJson(json, new TypeReference<Map<String, Object>>() {});
        if (envelope == null) {
            return null;
        }
        if (Boolean.FALSE.equals(envelope.get("success"))) {
            Object message = envelope.get("message");
            throw new ZCtcClientException("z-ctc " + where + " 返回失败: "
                    + (message != null ? String.valueOf(message) : "无 message"));
        }
        return JsonUtil.toPlainValue(envelope.get("data"));
    }

    private String read(InputStream is) throws Exception {
        if (is == null) {
            return null;
        }
        BufferedReader reader = new BufferedReader(new InputStreamReader(is, "UTF-8"));
        try {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
            return sb.toString().trim();
        } finally {
            reader.close();
        }
    }

    private static String trim(String s) {
        return s.length() > 500 ? s.substring(0, 500) + "…" : s;
    }
}
