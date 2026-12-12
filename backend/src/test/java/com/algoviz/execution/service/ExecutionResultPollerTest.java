package com.algoviz.execution.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algoviz.execution.api.ExecutionModuleService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

@ExtendWith(MockitoExtension.class)
class ExecutionResultPollerTest {

    @Mock
    private ExecutionModuleService executionService;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ListOperations<String, String> listOps;

    @Test
    void pollResultsDrainsValidResultAndHandlesMalformedEntriesSafely() {
        UUID jobId = UUID.randomUUID();
        String validJson = "{\"jobId\":\"" + jobId + "\",\"status\":\"COMPLETED\",\"stdout\":\"42\"}";
        when(redisTemplate.opsForList()).thenReturn(listOps);
        when(listOps.rightPop(ExecutionServiceImpl.SANDBOX_RESULTS_KEY))
                .thenReturn(validJson)
                .thenReturn("not-json")
                .thenReturn(null);

        ExecutionResultPoller poller =
                new ExecutionResultPoller(executionService, redisTemplate, new ObjectMapper());

        assertThatCode(poller::pollResults).doesNotThrowAnyException();
        verify(executionService).applySandboxResult(any());
    }
}
