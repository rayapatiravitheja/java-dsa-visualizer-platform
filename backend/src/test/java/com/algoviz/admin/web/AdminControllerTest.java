package com.algoviz.admin.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.algoviz.admin.api.AdminModuleService;
import com.algoviz.ai.api.AiModuleService;
import com.algoviz.core.config.SecurityConfig;
import com.algoviz.core.exception.ApiException;
import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.security.JwtAuthenticationFilter;
import com.algoviz.core.security.JwtService;
import com.algoviz.core.security.RestAccessDeniedHandler;
import com.algoviz.core.security.RestAuthenticationEntryPoint;
import com.algoviz.core.web.GlobalExceptionHandler;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.user.api.UserProfileDto;
import com.algoviz.user.domain.ThemePreference;
import com.algoviz.user.domain.UserRole;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminController.class)
@Import({
    SecurityConfig.class,
    GlobalExceptionHandler.class,
    JwtAuthenticationFilter.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminModuleService adminService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void studentAndInstructorRolesAreRejectedWith403Forbidden() throws Exception {
        when(jwtService.parseAccessToken("student-jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(UUID.randomUUID(), "ada", "STUDENT")));
        when(jwtService.parseAccessToken("instr-jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(UUID.randomUUID(), "prof", "INSTRUCTOR")));

        mockMvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer student-jwt"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/telemetry").header("Authorization", "Bearer instr-jwt"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminEndpointsManageUsersQuotasTelemetryAndAuditLogs() throws Exception {
        UUID adminId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        when(jwtService.parseAccessToken("admin-jwt"))
                .thenReturn(Optional.of(new AuthPrincipal(adminId, "root", "ADMIN")));

        UserProfileDto instr = new UserProfileDto(
                targetId,
                "prof@example.com",
                "prof_ada",
                "Prof Ada",
                null,
                UserRole.INSTRUCTOR,
                true,
                ThemePreference.SYSTEM,
                30,
                false,
                Instant.now());

        when(adminService.listUsers(eq(null), eq(null), eq(null), eq(PageRequest.of(0, 20))))
                .thenReturn(new PagedResponse<>(0, 20, 1, 1, false, List.of(instr)));
        when(adminService.provisionInstructor(eq(adminId), any())).thenReturn(instr);
        when(adminService.updateUserRole(adminId, adminId, UserRole.STUDENT))
                .thenThrow(ApiException.conflict("SELF_DEMOTION_FORBIDDEN", "Admins cannot demote themselves"));
        when(adminService.updateUserStatus(adminId, targetId, false))
                .thenReturn(new UserProfileDto(
                        targetId,
                        "prof@example.com",
                        "prof_ada",
                        "Prof Ada",
                        null,
                        UserRole.INSTRUCTOR,
                        false,
                        ThemePreference.SYSTEM,
                        30,
                        false,
                        Instant.now()));
        when(adminService.getQuotaConfig()).thenReturn(new AiModuleService.AiQuotaConfigDto(25, 500, 4000, 86400, true));
        when(adminService.updateQuotaConfig(eq(adminId), any()))
                .thenReturn(new AiModuleService.AiQuotaConfigDto(50, 1000, 4000, 3600, true));
        when(adminService.getSystemTelemetry())
                .thenReturn(new AdminModuleService.SystemTelemetryResponse("UP", "UP", "UP", 0, 12, 1));
        when(adminService.listAuditLogs(eq(null), eq(PageRequest.of(0, 20))))
                .thenReturn(new PagedResponse<>(
                        0,
                        20,
                        1,
                        1,
                        false,
                        List.of(new AdminModuleService.AuditLogItem(
                                UUID.randomUUID(),
                                adminId,
                                "PROVISION_INSTRUCTOR",
                                "USER",
                                targetId.toString(),
                                Map.of("role", "INSTRUCTOR"),
                                Instant.now()))));

        mockMvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer admin-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].role").value("INSTRUCTOR"));

        mockMvc.perform(post("/api/v1/admin/users/instructors")
                        .header("Authorization", "Bearer admin-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "prof@example.com",
                                  "username": "prof_ada",
                                  "displayName": "Prof Ada",
                                  "password": "StrongPass123!"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("INSTRUCTOR"));

        mockMvc.perform(patch("/api/v1/admin/users/{userId}/role", adminId)
                        .header("Authorization", "Bearer admin-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"STUDENT\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SELF_DEMOTION_FORBIDDEN"));

        mockMvc.perform(patch("/api/v1/admin/users/{userId}/status", targetId)
                        .header("Authorization", "Bearer admin-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/api/v1/admin/quotas").header("Authorization", "Bearer admin-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyUserLimit").value(25));

        mockMvc.perform(put("/api/v1/admin/quotas")
                        .header("Authorization", "Bearer admin-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dailyUserLimit": 50,
                                  "dailyGlobalLimit": 1000,
                                  "maxPromptChars": 4000,
                                  "cacheTtlSeconds": 3600,
                                  "aiEnabled": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyUserLimit").value(50));

        mockMvc.perform(get("/api/v1/admin/telemetry").header("Authorization", "Bearer admin-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postgresStatus").value("UP"));

        mockMvc.perform(get("/api/v1/admin/audit-logs").header("Authorization", "Bearer admin-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].action").value("PROVISION_INSTRUCTOR"));
    }
}
