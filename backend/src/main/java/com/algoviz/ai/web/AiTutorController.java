package com.algoviz.ai.web;

import com.algoviz.ai.api.AiModuleService;
import com.algoviz.core.security.AuthPrincipal;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai/tutor")
public class AiTutorController {

    private final AiModuleService aiService;

    public AiTutorController(AiModuleService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/ask")
    public AiModuleService.AiTutorResponse ask(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody AiModuleService.AiTutorAskRequest request) {
        return aiService.askTutor(principal.userId(), request);
    }

    @GetMapping("/quota")
    public AiModuleService.AiQuotaStatusResponse quota(@AuthenticationPrincipal AuthPrincipal principal) {
        return aiService.getQuotaStatus(principal.userId());
    }
}
