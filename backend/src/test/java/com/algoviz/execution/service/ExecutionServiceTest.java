package com.algoviz.execution.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algoviz.core.exception.ApiException;
import com.algoviz.execution.api.ExecutionModuleService;
import com.algoviz.execution.domain.ExecutionJobEntity;
import com.algoviz.execution.domain.ExecutionJobType;
import com.algoviz.execution.domain.ExecutionStatus;
import com.algoviz.execution.repository.CodeDraftRepository;
import com.algoviz.execution.repository.ExecutionJobRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class ExecutionServiceTest {

    @Mock
    private ExecutionJobRepository jobRepository;

    @Mock
    private CodeDraftRepository draftRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOps;

    @Mock
    private HashOperations<String, Object, Object> hashOps;

    @Mock
    private ListOperations<String, String> listOps;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private ExecutionServiceImpl executionService;

    @BeforeEach
    void setUp() {
        executionService = new ExecutionServiceImpl(
                jobRepository, draftRepository, redisTemplate, new ObjectMapper(), eventPublisher);
    }

    @Test
    void enqueueFreeformPushesToRedisAndReturns202Metadata() {
        UUID userId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.increment("rl:exec:" + userId)).thenReturn(1L);
        when(redisTemplate.opsForHash()).thenReturn(hashOps);
        when(redisTemplate.opsForList()).thenReturn(listOps);
        when(jobRepository.save(any())).thenAnswer(inv -> {
            ExecutionJobEntity e = inv.getArgument(0);
            setField(e, "id", jobId);
            return e;
        });

        ExecutionModuleService.ExecutionAcceptedResponse resp = executionService.enqueueFreeform(
                userId, new ExecutionModuleService.FreeformExecutionRequest("public class Main {}", "42"));

        assertThat(resp.jobId()).isEqualTo(jobId);
        assertThat(resp.status()).isEqualTo(ExecutionStatus.QUEUED);
        verify(listOps).leftPush(eq(ExecutionServiceImpl.SANDBOX_QUEUE_KEY), any());
    }

    @Test
    void enqueueFreeformRejectsWhenRateLimitExceeded() {
        UUID userId = UUID.randomUUID();
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.increment("rl:exec:" + userId)).thenReturn(11L);

        assertThatThrownBy(() -> executionService.enqueueFreeform(
                        userId, new ExecutionModuleService.FreeformExecutionRequest("class Main {}", "")))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
    }

    @Test
    void getJobBlocksNonOwnerStudentWith403() {
        UUID ownerId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();
        ExecutionJobEntity job = new ExecutionJobEntity();
        setField(job, "id", jobId);
        job.setUserId(ownerId);
        job.setJobType(ExecutionJobType.FREEFORM);
        job.setStatus(ExecutionStatus.COMPLETED);
        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));

        assertThatThrownBy(() -> executionService.getJob(otherId, "STUDENT", jobId))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void applySandboxResultUpdatesJobAndPublishesCompletionEventOnce() {
        UUID userId = UUID.randomUUID();
        UUID challengeId = UUID.randomUUID();
        UUID jobId = UUID.randomUUID();

        ExecutionJobEntity job = new ExecutionJobEntity();
        setField(job, "id", jobId);
        job.setUserId(userId);
        job.setJobType(ExecutionJobType.CHALLENGE);
        job.setChallengeId(challengeId);
        job.setStatus(ExecutionStatus.RUNNING);

        when(jobRepository.findById(jobId)).thenReturn(Optional.of(job));
        when(jobRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(redisTemplate.opsForHash()).thenReturn(hashOps);

        boolean applied = executionService.applySandboxResult(new ExecutionModuleService.SandboxResultMessage(
                jobId,
                ExecutionStatus.COMPLETED,
                "",
                "",
                null,
                0,
                25,
                1024,
                Map.of("passedTests", 3, "totalTests", 3, "verdict", "ACCEPTED")));

        assertThat(applied).isTrue();
        assertThat(job.getStatus()).isEqualTo(ExecutionStatus.COMPLETED);
        assertThat(job.getVerdictSummaryJson()).contains("\"passedTests\":3");
        verify(eventPublisher).publishEvent(any(ExecutionModuleService.ExecutionCompletedEvent.class));

        boolean duplicate = executionService.applySandboxResult(new ExecutionModuleService.SandboxResultMessage(
                jobId, ExecutionStatus.COMPLETED, "", "", null, 0, 25, 1024, Map.of()));
        assertThat(duplicate).isFalse();
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
