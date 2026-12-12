package com.algoviz.execution.web;

import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.execution.api.ExecutionModuleService;
import com.algoviz.execution.domain.DraftContextType;
import com.algoviz.execution.service.ExecutionSseService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1")
public class ExecutionController {

    private final ExecutionModuleService executionService;
    private final ExecutionSseService sseService;

    public ExecutionController(ExecutionModuleService executionService, ExecutionSseService sseService) {
        this.executionService = executionService;
        this.sseService = sseService;
    }

    @PostMapping("/executions")
    public ResponseEntity<ExecutionModuleService.ExecutionAcceptedResponse> submitExecution(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody ExecutionModuleService.FreeformExecutionRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(executionService.enqueueFreeform(principal.userId(), request));
    }

    @GetMapping("/executions/{jobId}")
    public ExecutionModuleService.ExecutionJobResponse getExecution(
            @AuthenticationPrincipal AuthPrincipal principal, @PathVariable UUID jobId) {
        return executionService.getJob(principal.userId(), principal.role(), jobId);
    }

    @GetMapping(value = "/executions/{jobId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamExecutionEvents(
            @AuthenticationPrincipal AuthPrincipal principal, @PathVariable UUID jobId) {
        return sseService.streamJob(principal.userId(), principal.role(), jobId);
    }

    @GetMapping("/drafts")
    public ExecutionModuleService.CodeDraftResponse getDraft(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam DraftContextType contextType,
            @RequestParam(required = false) UUID challengeId) {
        return executionService.getDraft(principal.userId(), contextType, challengeId);
    }

    @PutMapping("/drafts")
    public ExecutionModuleService.CodeDraftResponse upsertDraft(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody ExecutionModuleService.UpsertCodeDraftRequest request) {
        return executionService.upsertDraft(principal.userId(), request);
    }
}
