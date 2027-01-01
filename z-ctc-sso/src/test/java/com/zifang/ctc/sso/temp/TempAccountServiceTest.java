package com.zifang.ctc.sso.temp;

import com.zifang.ctc.sso.JwtUtil;
import com.zifang.ctc.sso.config.LocalTokenService;
import com.zifang.ctc.sso.model.UserInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TempAccountServiceTest {

    private static final String SECRET = "temp-account-test-secret";

    private JwtUtil jwtUtil;
    private TempAccountService tempAccountService;
    private LocalTokenService tokenService;

    @BeforeEach
    void setUp() throws Exception {
        jwtUtil = new JwtUtil(SECRET);
        tempAccountService = new TempAccountService();
        Field f = TempAccountService.class.getDeclaredField("jwtUtil");
        f.setAccessible(true);
        f.set(tempAccountService, jwtUtil);
        tokenService = new LocalTokenService(jwtUtil, tempAccountService);
    }

    @Test
    @DisplayName("临时账号 token 携带 userId/username/nickname，有效期内可被 LocalTokenService 识别")
    void activeTempTokenVerifies() {
        TempAccountService.TempAccountResult r =
                tempAccountService.openTempAccount("admin", "u-temp-1", 60_000L, "trial");
        assertNotNull(r);
        assertTrue(tempAccountService.isValid(r.token));

        JwtUtil.VerificationResult parsed = jwtUtil.verifyToken(r.token);
        assertTrue(parsed.isValid());
        assertEquals("u-temp-1", parsed.getClaims().get("userId"));
        assertEquals("temp_u-temp-1", parsed.getClaims().get("username"));
        assertEquals(Boolean.TRUE, parsed.getClaims().get("tempAccount"));

        UserInfo user = tokenService.verifyToken(r.token);
        assertNotNull(user);
        assertEquals("u-temp-1", user.getUserId());
        assertEquals("temp_u-temp-1", user.getUsername());
    }

    @Test
    @DisplayName("关闭临时账号后 token 立即被 LocalTokenService 拒绝")
    void closedTempTokenRejected() {
        TempAccountService.TempAccountResult r =
                tempAccountService.openTempAccount("admin", "u-temp-2", 60_000L, "trial");
        assertNotNull(tokenService.verifyToken(r.token));

        assertTrue(tempAccountService.closeTempAccount(r.record.recordId));
        assertFalse(tempAccountService.isValid(r.token));
        assertNull(tokenService.verifyToken(r.token));
    }

    @Test
    @DisplayName("过期临时账号即使 JWT 未过期也被拒绝")
    void expiredTempRecordRejected() {
        TempAccountService.TempAccountResult r =
                tempAccountService.openTempAccount("admin", "u-temp-3", 60_000L, "trial");
        r.record.expireAt = System.currentTimeMillis() - 1L;
        assertNull(tokenService.verifyToken(r.token));
    }

    @Test
    @DisplayName("普通 token 不受临时账号表影响；无 TempAccountService 时临时 token fail-closed")
    void normalTokenAllowedAndTempFailClosed() {
        Map<String, Object> claims = new HashMap<String, Object>();
        claims.put("userId", "100");
        claims.put("username", "alice");
        String normal = jwtUtil.generateToken(claims, 3600);
        UserInfo user = tokenService.verifyToken(normal);
        assertNotNull(user);
        assertEquals("100", user.getUserId());

        TempAccountService.TempAccountResult r =
                tempAccountService.openTempAccount("admin", "u-temp-4", 60_000L, "trial");
        assertNull(new LocalTokenService(jwtUtil).verifyToken(r.token));
    }
}
