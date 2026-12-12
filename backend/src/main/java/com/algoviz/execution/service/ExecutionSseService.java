package com.algoviz.execution.service;

import com.algoviz.execution.api.ExecutionModuleService;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class ExecutionSseService {

    private static final long SSE_TIMEOUT_MS = 35_000L;
    private static final int MAX_POLLS = 60;

    private final ExecutionModuleService executionService;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    public ExecutionSseService(ExecutionModuleService executionService) {
        this.executionService = executionService;
    }

    public SseEmitter streamJob(UUID actorUserId, String actorRole, UUID jobId) {
        // Verify ownership immediately before opening SSE stream
        ExecutionModuleService.ExecutionJobResponse initial = executionService.getJob(actorUserId, actorRole, jobId);
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);

        if (initial.status().isTerminal()) {
            sendAndComplete(emitter, initial);
            return emitter;
        }

        AtomicInteger attempts = new AtomicInteger(0);
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(
                () -> {
                    try {
                        ExecutionModuleService.ExecutionJobResponse snapshot =
                                executionService.getJob(actorUserId, actorRole, jobId);
                        emitter.send(SseEmitter.event().name("status").data(snapshot));
                        if (snapshot.status().isTerminal() || attempts.incrementAndGet() >= MAX_POLLS) {
                            emitter.complete();
                        }
                    } catch (IOException ex) {
                        emitter.completeWithError(ex);
                    }
                },
                0L,
                500L,
                TimeUnit.MILLISECONDS);

        emitter.onCompletion(() -> future.cancel(true));
        emitter.onTimeout(() -> {
            future.cancel(true);
            emitter.complete();
        });
        emitter.onError(ex -> future.cancel(true));
        return emitter;
    }

    private void sendAndComplete(SseEmitter emitter, ExecutionModuleService.ExecutionJobResponse snapshot) {
        try {
            emitter.send(SseEmitter.event().name("status").data(snapshot));
            emitter.complete();
        } catch (IOException ex) {
            emitter.completeWithError(ex);
        }
    }
}
