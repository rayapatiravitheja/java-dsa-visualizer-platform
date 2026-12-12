package com.algoviz.admin.service;

import com.algoviz.admin.api.AdminModuleService;
import com.algoviz.admin.domain.AuditLogEntity;
import com.algoviz.admin.repository.AuditLogRepository;
import com.algoviz.ai.api.AiModuleService;
import com.algoviz.auth.api.AuthModuleService;
import com.algoviz.auth.api.RegisterRequest;
import com.algoviz.core.web.CorrelationIdFilter;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.execution.api.ExecutionModuleService;
import com.algoviz.user.api.UserModuleService;
import com.algoviz.user.api.UserProfileDto;
import com.algoviz.user.domain.UserRole;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AdminServiceImpl implements AdminModuleService {

    private final UserModuleService userService;
    private final AuthModuleService authService;
    private final AiModuleService aiService;
    private final ExecutionModuleService executionService;
    private final AuditLogRepository auditLogRepository;
    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public AdminServiceImpl(
            UserModuleService userService,
            AuthModuleService authService,
            AiModuleService aiService,
            ExecutionModuleService executionService,
            AuditLogRepository auditLogRepository,
            JdbcTemplate jdbcTemplate,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper) {
        this.userService = userService;
        this.authService = authService;
        this.aiService = aiService;
        this.executionService = executionService;
        this.auditLogRepository = auditLogRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public PagedResponse<UserProfileDto> listUsers(UserRole role, Boolean active, String query, Pageable pageable) {
        return userService.searchUsers(role, active, query, pageable);
    }

    @Override
    @Transactional
    public UserProfileDto provisionInstructor(UUID actorAdminId, RegisterRequest request) {
        UserProfileDto created = authService.provisionInstructor(request);
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("username", created.username());
        details.put("email", created.email());
        details.put("role", created.role().name());
        recordAudit(actorAdminId, "PROVISION_INSTRUCTOR", "USER", created.id().toString(), details);
        return created;
    }

    @Override
    @Transactional
    public UserProfileDto updateUserRole(UUID actorAdminId, UUID targetUserId, UserRole role) {
        UserProfileDto updated = userService.updateUserRole(actorAdminId, targetUserId, role);
        recordAudit(
                actorAdminId,
                "UPDATE_USER_ROLE",
                "USER",
                targetUserId.toString(),
                Map.of("newRole", role.name()));
        return updated;
    }

    @Override
    @Transactional
    public UserProfileDto updateUserStatus(UUID actorAdminId, UUID targetUserId, boolean active) {
        UserProfileDto updated = userService.updateUserStatus(actorAdminId, targetUserId, active);
        if (!active) {
            authService.revokeAllSessionsForUser(targetUserId);
        }
        recordAudit(
                actorAdminId,
                active ? "ACTIVATE_USER" : "SUSPEND_USER",
                "USER",
                targetUserId.toString(),
                Map.of("active", active));
        return updated;
    }

    @Override
    public AiModuleService.AiQuotaConfigDto getQuotaConfig() {
        return aiService.getQuotaConfig();
    }

    @Override
    @Transactional
    public AiModuleService.AiQuotaConfigDto updateQuotaConfig(
            UUID actorAdminId, AiModuleService.UpdateAiQuotaConfigRequest request) {
        AiModuleService.AiQuotaConfigDto updated = aiService.updateQuotaConfig(actorAdminId, request);
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("dailyUserLimit", updated.dailyUserLimit());
        details.put("dailyGlobalLimit", updated.dailyGlobalLimit());
        details.put("maxPromptChars", updated.maxPromptChars());
        details.put("cacheTtlSeconds", updated.cacheTtlSeconds());
        details.put("aiEnabled", updated.aiEnabled());
        recordAudit(actorAdminId, "UPDATE_AI_QUOTA", "AI_QUOTA_CONFIG", "DEFAULT", details);
        return updated;
    }

    @Override
    public SystemTelemetryResponse getSystemTelemetry() {
        String postgresStatus = checkPostgresHealth();
        String redisStatus = checkRedisHealth();
        long queueDepth = executionService.countQueuedJobs();
        AiModuleService.AiTelemetrySnapshot aiTelemetry = aiService.getTodayTelemetry();
        return new SystemTelemetryResponse(
                "UP",
                postgresStatus,
                redisStatus,
                queueDepth,
                aiTelemetry.callsToday(),
                aiTelemetry.fallbackCountToday());
    }

    @Override
    public PagedResponse<AuditLogItem> listAuditLogs(String action, Pageable pageable) {
        Page<AuditLogEntity> page = (action == null || action.isBlank())
                ? auditLogRepository.findAllByOrderByCreatedAtDesc(pageable)
                : auditLogRepository.findByActionIgnoreCaseOrderByCreatedAtDesc(action.trim(), pageable);
        return PagedResponse.from(page.map(entity -> new AuditLogItem(
                entity.getId(),
                entity.getActorUserId(),
                entity.getAction(),
                entity.getTargetType(),
                entity.getTargetId(),
                readJsonMap(entity.getDetailsJson()),
                entity.getCreatedAt())));
    }

    private void recordAudit(
            UUID actorAdminId, String action, String targetType, String targetId, Map<String, Object> details) {
        AuditLogEntity log = new AuditLogEntity();
        log.setActorUserId(actorAdminId);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetailsJson(writeJson(details));
        log.setCorrelationId(MDC.get(CorrelationIdFilter.MDC_KEY));
        auditLogRepository.save(log);
    }

    private String checkPostgresHealth() {
        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            return result != null && result == 1 ? "UP" : "DOWN";
        } catch (Exception ex) {
            return "DOWN";
        }
    }

    private String checkRedisHealth() {
        try {
            var factory = redisTemplate.getConnectionFactory();
            if (factory == null) {
                return "DOWN";
            }
            try (var conn = factory.getConnection()) {
                String pong = conn.ping();
                return "PONG".equalsIgnoreCase(pong) ? "UP" : "DOWN";
            }
        } catch (Exception ex) {
            return "DOWN";
        }
    }

    private String writeJson(Map<String, Object> details) {
        try {
            return objectMapper.writeValueAsString(details);
        } catch (Exception ex) {
            return "{}";
        }
    }

    private Map<String, Object> readJsonMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Map.of();
        }
    }
}
