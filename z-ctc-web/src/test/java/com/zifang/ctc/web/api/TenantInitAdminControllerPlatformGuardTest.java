package com.zifang.ctc.web.api;

import com.zifang.ctc.core.domain.entity.TenantDO;
import com.zifang.ctc.core.init.TenantInitContext;
import com.zifang.ctc.core.init.TenantInitOrchestrator;
import com.zifang.ctc.core.init.TenantInitReport;
import com.zifang.ctc.core.service.PlatformAdminService;
import com.zifang.ctc.core.service.TenantService;
import com.zifang.ctc.core.tenant.TenantContext;
import com.zifang.util.core.meta.Result;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * TenantInitAdminController 平台管理员守卫测试.
 * <p>
 * 钉住口径: reinit / reinit-all / status 三个端点非平台管理员一律 403 且不触达 Service.
 */
@ExtendWith(MockitoExtension.class)
class TenantInitAdminControllerPlatformGuardTest {

    @Mock
    private TenantService tenantService;
    @Mock
    private TenantInitOrchestrator tenantInitOrchestrator;
    @Mock
    private PlatformAdminService platformAdminService;

    private TenantInitAdminController controller;

    @BeforeEach
    void setUp() {
        controller = new TenantInitAdminController(tenantService, tenantInitOrchestrator, platformAdminService);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    private void login(Long userId, String tenantCode, String roleCode) {
        TenantContext.set(TenantContext.TenantInfo.of(userId, tenantCode, null, roleCode));
    }

    @Test
    @DisplayName("非平台管理员调 reinit ⇒ 403 且不触达 Service")
    void reinitDenied() {
        login(1L, "tenant_a", "admin");
        when(platformAdminService.isPlatformAdmin(1L)).thenReturn(false);

        Result<TenantInitReport> r = controller.reinit("tenant_a");
        assertEquals(403, r.getCode());
        verify(tenantService, never()).findByTenantCode(anyString());
        verify(tenantInitOrchestrator, never()).runAfterTenantCreated(any());
    }

    @Test
    @DisplayName("非平台管理员调 reinit-all ⇒ 403 且不触达 Service")
    void reinitAllDenied() {
        login(1L, "tenant_a", "admin");
        when(platformAdminService.isPlatformAdmin(1L)).thenReturn(false);

        Result<List<TenantInitReport>> r = controller.reinitAll();
        assertEquals(403, r.getCode());
        verify(tenantService, never()).listAll();
        verify(tenantInitOrchestrator, never()).runAfterTenantCreated(any());
    }

    @Test
    @DisplayName("非平台管理员调 status ⇒ 403")
    void statusDenied() {
        login(1L, "tenant_a", "admin");
        when(platformAdminService.isPlatformAdmin(1L)).thenReturn(false);

        assertEquals(403, controller.status().getCode());
        verify(tenantInitOrchestrator, never()).listInitializers();
    }

    @Test
    @DisplayName("平台管理员调 reinit ⇒ 放行")
    void reinitAllowed() {
        login(9L, null, null);
        when(platformAdminService.isPlatformAdmin(9L)).thenReturn(true);
        TenantDO t = new TenantDO();
        t.setId(1L);
        t.setTenantCode("tenant_a");
        when(tenantService.findByTenantCode("tenant_a")).thenReturn(Optional.of(t));
        TenantInitReport report = new TenantInitReport("tenant_a");
        when(tenantInitOrchestrator.runAfterTenantCreated(any(TenantInitContext.class))).thenReturn(report);

        Result<TenantInitReport> r = controller.reinit("tenant_a");
        assertEquals(200, r.getCode());
        assertEquals(report, r.getData());
    }

    @Test
    @DisplayName("平台管理员调 status ⇒ 放行")
    void statusAllowed() {
        login(9L, null, null);
        when(platformAdminService.isPlatformAdmin(9L)).thenReturn(true);
        when(tenantInitOrchestrator.listInitializers()).thenReturn(List.of());

        Result<List<TenantInitAdminController.InitializerInfo>> r = controller.status();
        assertEquals(200, r.getCode());
        assertEquals(0, r.getData().size());
    }
}
