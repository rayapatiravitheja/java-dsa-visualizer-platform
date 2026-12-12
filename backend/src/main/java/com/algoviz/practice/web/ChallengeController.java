package com.algoviz.practice.web;

import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.practice.api.PracticeModuleService;
import com.algoviz.practice.domain.ChallengeDifficulty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/challenges")
public class ChallengeController {

    private final PracticeModuleService practiceService;

    public ChallengeController(PracticeModuleService practiceService) {
        this.practiceService = practiceService;
    }

    @GetMapping
    public PagedResponse<PracticeModuleService.ChallengeSummary> listChallenges(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) String topicSlug,
            @RequestParam(required = false) ChallengeDifficulty difficulty) {
        return practiceService.listChallenges(
                principal.userId(), topicSlug, difficulty, PageRequest.of(page, size));
    }

    @GetMapping("/{slug}")
    public PracticeModuleService.ChallengeDetailResponse getChallenge(
            @PathVariable @Pattern(regexp = "^[a-z0-9-]+$") String slug) {
        return practiceService.getChallengeBySlug(slug);
    }

    @PostMapping("/{slug}/submit")
    public ResponseEntity<PracticeModuleService.SubmissionAcceptedResponse> submitSolution(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable @Pattern(regexp = "^[a-z0-9-]+$") String slug,
            @Valid @RequestBody PracticeModuleService.ChallengeSubmitRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(practiceService.submitChallenge(principal.userId(), slug, request));
    }

    @GetMapping("/{slug}/submissions")
    public PagedResponse<PracticeModuleService.ChallengeSubmissionItem> listSubmissions(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable @Pattern(regexp = "^[a-z0-9-]+$") String slug,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return practiceService.listUserSubmissions(principal.userId(), slug, PageRequest.of(page, size));
    }
}
