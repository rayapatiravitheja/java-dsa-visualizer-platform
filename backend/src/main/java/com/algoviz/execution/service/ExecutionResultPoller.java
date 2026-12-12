package com.algoviz.execution.service;

import com.algoviz.execution.api.ExecutionModuleService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnBean(ExecutionServiceImpl.class)
public class ExecutionResultPoller {

    private static final Logger log = LoggerFactory.getLogger(ExecutionResultPoller.class);
    private static final int MAX_BATCH_PER_TICK = 25;

    private final ExecutionModuleService executionService;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public ExecutionResultPoller(
            ExecutionModuleService executionService, StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.executionService = executionService;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelay = 250)
    public void pollResults() {
        for (int i = 0; i < MAX_BATCH_PER_TICK; i++) {
            String json;
            try {
                json = redisTemplate.opsForList().rightPop(ExecutionServiceImpl.SANDBOX_RESULTS_KEY);
            } catch (RuntimeException ex) {
                log.debug("Sandbox result queue poll skipped: {}", ex.getMessage());
                return;
            }
            if (json == null || json.isBlank()) {
                return;
            }
            try {
                ExecutionModuleService.SandboxResultMessage msg =
                        objectMapper.readValue(json, ExecutionModuleService.SandboxResultMessage.class);
                executionService.applySandboxResult(msg);
            } catch (Exception ex) {
                log.warn("Failed to process sandbox result payload: {}", ex.getMessage());
            }
        }
    }
}
