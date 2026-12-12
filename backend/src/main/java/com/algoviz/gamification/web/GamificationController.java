package com.algoviz.gamification.web;

import com.algoviz.core.security.AuthPrincipal;
import com.algoviz.core.web.PagedResponse;
import com.algoviz.gamification.service.GamificationServiceImpl;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/gamification")
public class GamificationController {

    private final GamificationServiceImpl gamificationService;

    public GamificationController(GamificationServiceImpl gamificationService) {
        this.gamificationService = gamificationService;
    }

    @GetMapping("/me")
    public GamificationServiceImpl.GamificationProfileResponse myStats(
            @AuthenticationPrincipal AuthPrincipal principal) {
        return gamificationService.getProfile(principal.userId());
    }

    @GetMapping("/leaderboard")
    public PagedResponse<GamificationServiceImpl.LeaderboardEntry> leaderboard(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return gamificationService.getLeaderboard(PageRequest.of(page, size));
    }
}
