package com.zifang.ctc.web.api;

import com.zifang.ctc.core.domain.entity.AccountDO;
import com.zifang.ctc.core.domain.entity.MembershipDO;
import com.zifang.ctc.core.domain.entity.UserDO;
import com.zifang.ctc.core.domain.mapper.AccountMapper;
import com.zifang.ctc.core.domain.mapper.LoginLogMapper;
import com.zifang.ctc.core.domain.mapper.MembershipMapper;
import com.zifang.ctc.core.domain.mapper.UserMapper;
import com.zifang.ctc.sso.JwtUtil;
import com.zifang.ctc.sso.config.SsoProperties;
import com.zifang.ctc.web.api.request.SwitchTenantRequest;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会话上下文 cookie（可读那份）的下发与清除。
 *
 * <p>背景：token cookie 是 HttpOnly，前端读不到租户 ⇒ 首屏为拿租户只能再打一次
 * whoami。这份 cookie 让前端同步读到租户码（只放租户，不是凭据），省掉那次往返；
 * 会话是否有效仍由 token cookie + 后端判定。</p>
 */
@ExtendWith(MockitoExtension.class)
class AuthnControllerSessionContextCookieTest {

    private static final String COOKIE_NAME = "sso_token";
    private static final String COOKIE_TOKEN = "cookie-jwt-token";
    private static final String CTX_COOKIE_NAME = "sso_ctx";

    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private AccountMapper accountMapper;
    @Mock
    private SsoProperties ssoProperties;
    @Mock
    private UserMapper userMapper;
    @Mock
    private MembershipMapper membershipMapper;
    @Mock
    private LoginLogMapper loginLogMapper;

    @InjectMocks
    private AuthnController controller;

    @BeforeEach
    void injectDependencies() {
        ReflectionTestUtils.setField(controller, "jwtUtil", jwtUtil);
        ReflectionTestUtils.setField(controller, "accountMapper", accountMapper);
        ReflectionTestUtils.setField(controller, "ssoProperties", ssoProperties);
        ReflectionTestUtils.setField(controller, "userMapper", userMapper);
        ReflectionTestUtils.setField(controller, "membershipMapper", membershipMapper);
    }

    @Test
    @DisplayName("切租户时同时下发可读的会话上下文 cookie（值=租户码，非 HttpOnly）")
    void selectTenantWritesReadableSessionContextCookie() {
        when(ssoProperties.getEffectiveTokenCookieNames()).thenReturn(List.of(COOKIE_NAME));
        when(jwtUtil.verifyToken(COOKIE_TOKEN))
                .thenReturn(new JwtUtil.VerificationResult(true, Map.of("userId", "7"), null));
        when(userMapper.selectById(7L)).thenReturn(user(7L));
        when(membershipMapper.selectByUserAndTenant(7L, "acme")).thenReturn(activeMembership(7L, "acme"));
        when(accountMapper.selectById(7L)).thenReturn(account(7L));
        when(jwtUtil.generateToken(anyMap(), anyLong())).thenReturn("new-token");
        when(ssoProperties.getTokenCookieName()).thenReturn(COOKIE_NAME);
        when(ssoProperties.getSessionContextCookieName()).thenReturn(CTX_COOKIE_NAME);

        SwitchTenantRequest req = new SwitchTenantRequest();
        req.setTenantCode("acme");

        HttpServletResponse resp = mock(HttpServletResponse.class);
        controller.selectTenant(req, cookieOnlyRequest(), resp);

        String ctxCookie = findCookie(resp, CTX_COOKIE_NAME);
        assertNotNull(ctxCookie, "应下发会话上下文 cookie");
        assertTrue(ctxCookie.startsWith(CTX_COOKIE_NAME + "=acme"), "值应为当前租户码: " + ctxCookie);
        assertFalse(ctxCookie.contains("HttpOnly"), "这份 cookie 必须前端可读: " + ctxCookie);
        assertTrue(ctxCookie.contains("Max-Age=28800"), "寿命应与 token cookie 一致: " + ctxCookie);
    }

    @Test
    @DisplayName("登出时清掉会话上下文 cookie（前端不能以为还在登录态）")
    void logoutClearsSessionContextCookie() {
        when(ssoProperties.getEffectiveTokenCookieNames()).thenReturn(List.of(COOKIE_NAME));
        when(ssoProperties.getSessionContextCookieName()).thenReturn(CTX_COOKIE_NAME);

        HttpServletResponse resp = mock(HttpServletResponse.class);
        controller.logout(mock(HttpServletRequest.class), resp);

        String ctxCookie = findCookie(resp, CTX_COOKIE_NAME);
        assertNotNull(ctxCookie, "登出应下发会话上下文 cookie 的清除指令");
        assertTrue(ctxCookie.contains("Max-Age=0"), "清除指令应立即过期: " + ctxCookie);
    }

    @Test
    @DisplayName("whoami 在缺少会话上下文 cookie 时补写（老会话自动升级，不用退出重登）")
    void whoamiWritesSessionContextCookieWhenAbsent() {
        when(ssoProperties.getSessionContextCookieName()).thenReturn(CTX_COOKIE_NAME);
        when(ssoProperties.getEffectiveTokenCookieNames()).thenReturn(List.of(COOKIE_NAME));
        when(jwtUtil.verifyToken(COOKIE_TOKEN))
                .thenReturn(new JwtUtil.VerificationResult(true,
                        Map.of("userId", "7", "tenantCode", "acme"), null));

        HttpServletResponse resp = mock(HttpServletResponse.class);
        controller.whoami(cookieOnlyRequest(), resp);

        String ctxCookie = findCookie(resp, CTX_COOKIE_NAME);
        assertNotNull(ctxCookie, "whoami 应补写会话上下文 cookie");
        assertTrue(ctxCookie.startsWith(CTX_COOKIE_NAME + "=acme"), "值应为当前租户码: " + ctxCookie);
        assertFalse(ctxCookie.contains("HttpOnly"), "这份 cookie 必须前端可读: " + ctxCookie);
    }

    @Test
    @DisplayName("whoami 在已有同值 cookie 时不重复下发")
    void whoamiDoesNotRewriteExistingSessionContextCookie() {
        when(ssoProperties.getSessionContextCookieName()).thenReturn(CTX_COOKIE_NAME);
        when(ssoProperties.getEffectiveTokenCookieNames()).thenReturn(List.of(COOKIE_NAME));
        when(jwtUtil.verifyToken(COOKIE_TOKEN))
                .thenReturn(new JwtUtil.VerificationResult(true,
                        Map.of("userId", "7", "tenantCode", "acme"), null));

        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn(null);
        when(request.getCookies()).thenReturn(new Cookie[]{
                new Cookie(COOKIE_NAME, COOKIE_TOKEN),
                new Cookie(CTX_COOKIE_NAME, "acme")
        });

        HttpServletResponse resp = mock(HttpServletResponse.class);
        controller.whoami(request, resp);

        verify(resp, never()).addHeader(eq("Set-Cookie"), argThat(v -> v != null && v.startsWith(CTX_COOKIE_NAME + "=")));
    }

    // ------------------------------------------------------------------
    // 工具
    // ------------------------------------------------------------------

    private static String findCookie(HttpServletResponse resp, String name) {
        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        verify(resp, atLeastOnce()).addHeader(eq("Set-Cookie"), captor.capture());
        return captor.getAllValues().stream()
                .filter(value -> value.startsWith(name + "="))
                .findFirst()
                .orElse(null);
    }

    private static HttpServletRequest cookieOnlyRequest() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("Authorization")).thenReturn(null);
        when(request.getCookies()).thenReturn(new Cookie[]{new Cookie(COOKIE_NAME, COOKIE_TOKEN)});
        return request;
    }

    private static UserDO user(Long id) {
        UserDO u = new UserDO();
        u.setId(id);
        u.setUserNo("U" + id);
        u.setUsername("u" + id);
        u.setNickname("u" + id);
        u.setEmail("u" + id + "@example.com");
        u.setStatus(1);
        return u;
    }

    private static MembershipDO activeMembership(Long userId, String tenantCode) {
        MembershipDO m = new MembershipDO();
        m.setId(1L);
        m.setUserId(userId);
        m.setTenantCode(tenantCode);
        m.setRoleCode("owner");
        m.setMemberStatus(1);
        return m;
    }

    private static AccountDO account(Long id) {
        AccountDO a = new AccountDO();
        a.setId(id);
        a.setAccountNo("U" + id);
        a.setUsername("u" + id);
        a.setNickname("u" + id);
        a.setStatus(1);
        a.setAccountType(2);
        return a;
    }
}
