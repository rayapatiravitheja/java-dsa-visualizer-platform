package com.algoviz.analytics.web;

import com.algoviz.analytics.api.AnalyticsModuleService;
import com.algoviz.core.security.AuthPrincipal;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics/me")
public class AnalyticsController {

    private final AnalyticsModuleService analyticsService;

    public AnalyticsController(AnalyticsModuleService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    public AnalyticsModuleService.StudentProgressSummaryResponse summary(
            @AuthenticationPrincipal AuthPrincipal principal) {
        return analyticsService.getMyProgressSummary(principal.userId());
    }

    @GetMapping("/topics")
    public List<AnalyticsModuleService.TopicMasteryItem> topics(@AuthenticationPrincipal AuthPrincipal principal) {
        return analyticsService.getMyTopicMastery(principal.userId());
    }

    @GetMapping("/recommendations")
    public List<AnalyticsModuleService.TopicRecommendation> recommendations(
            @AuthenticationPrincipal AuthPrincipal principal) {
        return analyticsService.getMyRecommendations(principal.userId());
    }
}
