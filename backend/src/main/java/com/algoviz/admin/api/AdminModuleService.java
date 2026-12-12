package com.algoviz.admin.api;

import com.algoviz.ai.api.AiModuleService;
import com.algoviz.auth.api.RegisterRequest;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.user.api.UserProfileDto;
import com.algoviz.user.domain.UserRole;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface AdminModuleService {

    record UpdateUserRoleRequest(@NotNull UserRole role) {}

    record UpdateUserStatusRequest(@NotNull Boolean active) {}

    record SystemTelemetryResponse(
            String apiStatus,
            String postgresStatus,
            String redisStatus,
            long sandboxQueueDepth,
            long aiCallsToday,
            long aiFallbackCountToday) {}

    record AuditLogItem(
            UUID id,
            UUID actorUserId,
            String action,
            String targetType,
            String targetId,
            Map<String, Object> detailsJson,
            Instant createdAt) {}

    PagedResponse<UserProfileDto> listUsers(UserRole role, Boolean active, String query, Pageable pageable);

    UserProfileDto provisionInstructor(UUID actorAdminId, RegisterRequest request);

    UserProfileDto updateUserRole(UUID actorAdminId, UUID targetUserId, UserRole role);

    UserProfileDto updateUserStatus(UUID actorAdminId, UUID targetUserId, boolean active);

    AiModuleService.AiQuotaConfigDto getQuotaConfig();

    AiModuleService.AiQuotaConfigDto updateQuotaConfig(
            UUID actorAdminId, AiModuleService.UpdateAiQuotaConfigRequest request);

    SystemTelemetryResponse getSystemTelemetry();

    PagedResponse<AuditLogItem> listAuditLogs(String action, Pageable pageable);
}
