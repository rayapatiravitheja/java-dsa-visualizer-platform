package com.algoviz.admin.web;

import com.algoviz.admin.api.AdminModuleService;
import com.algoviz.ai.api.AiModuleService;
import com.algoviz.auth.api.RegisterRequest;
import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.user.api.UserProfileDto;
import com.algoviz.user.domain.UserRole;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminModuleService adminService;

    public AdminController(AdminModuleService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public PagedResponse<UserProfileDto> listUsers(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) @Size(max = 100) String query) {
        return adminService.listUsers(role, active, query, PageRequest.of(page, size));
    }

    @PostMapping("/users/instructors")
    public ResponseEntity<UserProfileDto> provisionInstructor(
            @AuthenticationPrincipal AuthPrincipal principal, @Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.provisionInstructor(principal.userId(), request));
    }

    @PatchMapping("/users/{userId}/role")
    public UserProfileDto updateUserRole(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID userId,
            @Valid @RequestBody AdminModuleService.UpdateUserRoleRequest request) {
        return adminService.updateUserRole(principal.userId(), userId, request.role());
    }

    @PatchMapping("/users/{userId}/status")
    public UserProfileDto updateUserStatus(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable UUID userId,
            @Valid @RequestBody AdminModuleService.UpdateUserStatusRequest request) {
        return adminService.updateUserStatus(principal.userId(), userId, request.active());
    }

    @GetMapping("/quotas")
    public AiModuleService.AiQuotaConfigDto getQuotaConfig() {
        return adminService.getQuotaConfig();
    }

    @PutMapping("/quotas")
    public AiModuleService.AiQuotaConfigDto updateQuotaConfig(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody AiModuleService.UpdateAiQuotaConfigRequest request) {
        return adminService.updateQuotaConfig(principal.userId(), request);
    }

    @GetMapping("/telemetry")
    public AdminModuleService.SystemTelemetryResponse getSystemTelemetry() {
        return adminService.getSystemTelemetry();
    }

    @GetMapping("/audit-logs")
    public PagedResponse<AdminModuleService.AuditLogItem> listAuditLogs(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) String action) {
        return adminService.listAuditLogs(action, PageRequest.of(page, size));
    }
}
