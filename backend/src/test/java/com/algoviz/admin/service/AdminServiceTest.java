package com.algoviz.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algoviz.admin.api.AdminModuleService;
import com.algoviz.admin.domain.AuditLogEntity;
import com.algoviz.admin.repository.AuditLogRepository;
import com.algoviz.ai.api.AiModuleService;
import com.algoviz.auth.api.AuthModuleService;
import com.algoviz.auth.api.RegisterRequest;
import com.algoviz.execution.api.ExecutionModuleService;
import com.algoviz.user.api.UserModuleService;
import com.algoviz.user.api.UserProfileDto;
import com.algoviz.user.domain.ThemePreference;
import com.algoviz.user.domain.UserRole;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private UserModuleService userService;

    @Mock
    private AuthModuleService authService;

    @Mock
    private AiModuleService aiService;

    @Mock
    private ExecutionModuleService executionService;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private StringRedisTemplate redisTemplate;

    private AdminModuleService adminService;

    @BeforeEach
    void setUp() {
        adminService = new AdminServiceImpl(
                userService,
                authService,
                aiService,
                executionService,
                auditLogRepository,
                jdbcTemplate,
                redisTemplate,
                new ObjectMapper());
    }

    @Test
    void provisionInstructorCreatesUserAndWritesImmutableAuditLog() {
        UUID adminId = UUID.randomUUID();
        UUID instrId = UUID.randomUUID();
        RegisterRequest req = new RegisterRequest("prof@example.com", "prof_grace", "Grace Hopper", "StrongPass123!");
        UserProfileDto created = new UserProfileDto(
                instrId,
                "prof@example.com",
                "prof_grace",
                "Grace Hopper",
                null,
                UserRole.INSTRUCTOR,
                true,
                ThemePreference.SYSTEM,
                30,
                false,
                Instant.now());
        when(authService.provisionInstructor(req)).thenReturn(created);
        when(auditLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UserProfileDto result = adminService.provisionInstructor(adminId, req);

        assertThat(result.role()).isEqualTo(UserRole.INSTRUCTOR);
        ArgumentCaptor<AuditLogEntity> logCaptor = ArgumentCaptor.forClass(AuditLogEntity.class);
        verify(auditLogRepository).save(logCaptor.capture());
        assertThat(logCaptor.getValue().getActorUserId()).isEqualTo(adminId);
        assertThat(logCaptor.getValue().getAction()).isEqualTo("PROVISION_INSTRUCTOR");
        assertThat(logCaptor.getValue().getTargetId()).isEqualTo(instrId.toString());
    }

    @Test
    void suspendUserRevokesRedisRefreshTokensImmediatelyAndAudits() {
        UUID adminId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        UserProfileDto suspended = new UserProfileDto(
                targetId,
                "student@example.com",
                "bad_student",
                "Bad Student",
                null,
                UserRole.STUDENT,
                false,
                ThemePreference.SYSTEM,
                30,
                false,
                Instant.now());
        when(userService.updateUserStatus(adminId, targetId, false)).thenReturn(suspended);
        when(auditLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UserProfileDto result = adminService.updateUserStatus(adminId, targetId, false);

        assertThat(result.active()).isFalse();
        verify(authService).revokeAllSessionsForUser(targetId);
        ArgumentCaptor<AuditLogEntity> logCaptor = ArgumentCaptor.forClass(AuditLogEntity.class);
        verify(auditLogRepository).save(logCaptor.capture());
        assertThat(logCaptor.getValue().getAction()).isEqualTo("SUSPEND_USER");
    }

    @Test
    void activateUserDoesNotRevokeTokensAndAudits() {
        UUID adminId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        UserProfileDto activated = new UserProfileDto(
                targetId,
                "student@example.com",
                "good_student",
                "Good Student",
                null,
                UserRole.STUDENT,
                true,
                ThemePreference.SYSTEM,
                30,
                false,
                Instant.now());
        when(userService.updateUserStatus(adminId, targetId, true)).thenReturn(activated);
        when(auditLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        adminService.updateUserStatus(adminId, targetId, true);

        verify(authService, never()).revokeAllSessionsForUser(targetId);
        ArgumentCaptor<AuditLogEntity> logCaptor = ArgumentCaptor.forClass(AuditLogEntity.class);
        verify(auditLogRepository).save(logCaptor.capture());
        assertThat(logCaptor.getValue().getAction()).isEqualTo("ACTIVATE_USER");
    }

    @Test
    void updateQuotaConfigPersistsAndWritesAuditLog() {
        UUID adminId = UUID.randomUUID();
        AiModuleService.UpdateAiQuotaConfigRequest req =
                new AiModuleService.UpdateAiQuotaConfigRequest(40, 1000, 4000, 3600, true);
        AiModuleService.AiQuotaConfigDto updated = new AiModuleService.AiQuotaConfigDto(40, 1000, 4000, 3600, true);
        when(aiService.updateQuotaConfig(adminId, req)).thenReturn(updated);
        when(auditLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AiModuleService.AiQuotaConfigDto result = adminService.updateQuotaConfig(adminId, req);

        assertThat(result.dailyUserLimit()).isEqualTo(40);
        ArgumentCaptor<AuditLogEntity> logCaptor = ArgumentCaptor.forClass(AuditLogEntity.class);
        verify(auditLogRepository).save(logCaptor.capture());
        assertThat(logCaptor.getValue().getAction()).isEqualTo("UPDATE_AI_QUOTA");
    }

    @Test
    void systemTelemetryReportsDependencyStatusSafelyEvenWhenRedisDown() {
        when(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).thenReturn(1);
        RedisConnectionFactory factory = mock(RedisConnectionFactory.class);
        RedisConnection connection = mock(RedisConnection.class);
        when(redisTemplate.getConnectionFactory()).thenReturn(factory);
        when(factory.getConnection()).thenReturn(connection);
        when(connection.ping()).thenThrow(new RuntimeException("Redis connection refused"));
        when(executionService.countQueuedJobs()).thenReturn(3L);
        when(aiService.getTodayTelemetry()).thenReturn(new AiModuleService.AiTelemetrySnapshot(18L, 2L));

        AdminModuleService.SystemTelemetryResponse telemetry = adminService.getSystemTelemetry();

        assertThat(telemetry.apiStatus()).isEqualTo("UP");
        assertThat(telemetry.postgresStatus()).isEqualTo("UP");
        assertThat(telemetry.redisStatus()).isEqualTo("DOWN");
        assertThat(telemetry.sandboxQueueDepth()).isEqualTo(3L);
        assertThat(telemetry.aiCallsToday()).isEqualTo(18L);
        assertThat(telemetry.aiFallbackCountToday()).isEqualTo(2L);
    }
}
