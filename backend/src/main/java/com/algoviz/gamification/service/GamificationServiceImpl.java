package com.algoviz.gamification.service;

import com.algoviz.core.web.PagedResponse;
import com.algoviz.gamification.domain.BadgeEntity;
import com.algoviz.gamification.domain.UserBadgeEntity;
import com.algoviz.gamification.domain.UserGamificationStatsEntity;
import com.algoviz.gamification.repository.BadgeRepository;
import com.algoviz.gamification.repository.UserBadgeRepository;
import com.algoviz.gamification.repository.UserGamificationStatsRepository;
import com.algoviz.learning.api.LearningModuleService;
import com.algoviz.practice.api.PracticeModuleService;
import com.algoviz.user.api.UserModuleService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GamificationServiceImpl {

    private static final Logger log = LoggerFactory.getLogger(GamificationServiceImpl.class);

    public record EarnedBadgeDto(String code, String name, String description, Instant awardedAt) {}

    public record GamificationProfileResponse(
            int totalXp, int currentStreakDays, int longestStreakDays, List<EarnedBadgeDto> badges) {}

    public record LeaderboardEntry(int rank, String displayName, int totalXp, int currentStreakDays) {}

    private final UserGamificationStatsRepository statsRepository;
    private final BadgeRepository badgeRepository;
    private final UserBadgeRepository userBadgeRepository;
    private final UserModuleService userService;
    private final LearningModuleService learningService;
    private final PracticeModuleService practiceService;
    private final Clock clock;

    @Autowired
    public GamificationServiceImpl(
            UserGamificationStatsRepository statsRepository,
            BadgeRepository badgeRepository,
            UserBadgeRepository userBadgeRepository,
            UserModuleService userService,
            LearningModuleService learningService,
            PracticeModuleService practiceService) {
        this(
                statsRepository,
                badgeRepository,
                userBadgeRepository,
                userService,
                learningService,
                practiceService,
                Clock.systemUTC());
    }

    GamificationServiceImpl(
            UserGamificationStatsRepository statsRepository,
            BadgeRepository badgeRepository,
            UserBadgeRepository userBadgeRepository,
            UserModuleService userService) {
        this(statsRepository, badgeRepository, userBadgeRepository, userService, null, null, Clock.systemUTC());
    }

    GamificationServiceImpl(
            UserGamificationStatsRepository statsRepository,
            BadgeRepository badgeRepository,
            UserBadgeRepository userBadgeRepository,
            UserModuleService userService,
            LearningModuleService learningService,
            PracticeModuleService practiceService,
            Clock clock) {
        this.statsRepository = statsRepository;
        this.badgeRepository = badgeRepository;
        this.userBadgeRepository = userBadgeRepository;
        this.userService = userService;
        this.learningService = learningService;
        this.practiceService = practiceService;
        this.clock = clock;
    }

    public GamificationProfileResponse getProfile(UUID userId) {
        UserGamificationStatsEntity stats = statsRepository.findById(userId).orElse(null);
        List<UserBadgeEntity> userBadges = userBadgeRepository.findByUserIdOrderByAwardedAtDesc(userId);
        Map<UUID, BadgeEntity> badgeMap = userBadges.isEmpty()
                ? Map.of()
                : badgeRepository
                        .findAllById(userBadges.stream().map(UserBadgeEntity::getBadgeId).toList())
                        .stream()
                        .collect(Collectors.toMap(BadgeEntity::getId, b -> b));
        List<EarnedBadgeDto> earned = userBadges.stream()
                .filter(ub -> badgeMap.containsKey(ub.getBadgeId()))
                .map(ub -> {
                    BadgeEntity b = badgeMap.get(ub.getBadgeId());
                    return new EarnedBadgeDto(b.getCode(), b.getName(), b.getDescription(), ub.getAwardedAt());
                })
                .toList();
        return new GamificationProfileResponse(
                stats != null ? stats.getTotalXp() : 0,
                stats != null ? stats.getCurrentStreakDays() : 0,
                stats != null ? stats.getLongestStreakDays() : 0,
                earned);
    }

    public PagedResponse<LeaderboardEntry> getLeaderboard(Pageable pageable) {
        Page<UserGamificationStatsEntity> page = statsRepository.findAllByOrderByTotalXpDesc(pageable);
        AtomicInteger rankCounter = new AtomicInteger(page.getNumber() * page.getSize() + 1);
        Page<LeaderboardEntry> mapped = page.map(s -> {
            var profile = userService.getProfile(s.getUserId());
            String name = profile.leaderboardOptIn() ? profile.displayName() : "Anonymous Learner";
            return new LeaderboardEntry(
                    rankCounter.getAndIncrement(), name, s.getTotalXp(), s.getCurrentStreakDays());
        });
        return PagedResponse.from(mapped);
    }

    @EventListener
    @Transactional
    public void onLessonCompleted(LearningModuleService.LessonCompletedEvent event) {
        try {
            recordActivity(event.userId(), 20, true, false, false, 0);
        } catch (RuntimeException ex) {
            log.warn("Gamification update failed on lesson completion for user {}: {}", event.userId(), ex.getMessage());
        }
    }

    @EventListener
    @Transactional
    public void onQuizSubmitted(PracticeModuleService.QuizSubmittedEvent event) {
        if (event.passed()) {
            try {
                recordActivity(event.userId(), 30, false, false, true, event.scorePct());
            } catch (RuntimeException ex) {
                log.warn(
                        "Gamification update failed on quiz submission for user {}: {}",
                        event.userId(),
                        ex.getMessage());
            }
        }
    }

    @EventListener
    @Transactional
    public void onChallengeAccepted(PracticeModuleService.ChallengeAcceptedEvent event) {
        try {
            recordActivity(event.userId(), 50, false, true, false, 0);
        } catch (RuntimeException ex) {
            log.warn(
                    "Gamification update failed on challenge acceptance for user {}: {}",
                    event.userId(),
                    ex.getMessage());
        }
    }

    private void recordActivity(
            UUID userId,
            int baseXp,
            boolean lessonCompletedEvent,
            boolean challengeAcceptedEvent,
            boolean quizPassedEvent,
            int quizScorePct) {
        UserGamificationStatsEntity stats = statsRepository.findById(userId).orElseGet(() -> {
            UserGamificationStatsEntity created = new UserGamificationStatsEntity();
            created.setUserId(userId);
            return created;
        });
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        if (stats.getLastActiveDate() == null) {
            stats.setCurrentStreakDays(1);
        } else if (stats.getLastActiveDate().equals(today.minusDays(1))) {
            stats.setCurrentStreakDays(stats.getCurrentStreakDays() + 1);
        } else if (!stats.getLastActiveDate().equals(today)) {
            stats.setCurrentStreakDays(1);
        }
        stats.setLongestStreakDays(Math.max(stats.getLongestStreakDays(), stats.getCurrentStreakDays()));
        stats.setLastActiveDate(today);
        stats.setTotalXp(stats.getTotalXp() + baseXp);

        int bonusXp = evaluateAndAwardBadges(
                userId, stats, lessonCompletedEvent, challengeAcceptedEvent, quizPassedEvent, quizScorePct);
        if (bonusXp > 0) {
            stats.setTotalXp(stats.getTotalXp() + bonusXp);
        }
        statsRepository.save(stats);
    }

    private int evaluateAndAwardBadges(
            UUID userId,
            UserGamificationStatsEntity stats,
            boolean lessonCompletedEvent,
            boolean challengeAcceptedEvent,
            boolean quizPassedEvent,
            int quizScorePct) {
        List<BadgeEntity> badges = badgeRepository.findAll();
        if (badges.isEmpty()) {
            return 0;
        }
        long lessonsCount = lessonCompletedEvent
                ? Math.max(1L, learningService != null ? learningService.countCompletedLessons(userId) : 1L)
                : (learningService != null ? learningService.countCompletedLessons(userId) : 0L);
        long challengesCount = challengeAcceptedEvent
                ? Math.max(
                        1L,
                        practiceService != null
                                ? practiceService.findSolvedChallengeIdsByUser(userId).size()
                                : 1L)
                : (practiceService != null
                        ? practiceService.findSolvedChallengeIdsByUser(userId).size()
                        : 0L);
        long quizzesPassedCount = quizPassedEvent
                ? Math.max(1L, practiceService != null ? practiceService.countPassedQuizzesByUser(userId) : 1L)
                : (practiceService != null ? practiceService.countPassedQuizzesByUser(userId) : 0L);

        int awardedXp = 0;
        Instant now = clock.instant();
        for (BadgeEntity badge : badges) {
            if (!isEligible(
                    badge,
                    stats.getTotalXp(),
                    stats.getLongestStreakDays(),
                    lessonsCount,
                    challengesCount,
                    quizzesPassedCount,
                    quizScorePct)) {
                continue;
            }
            if (userBadgeRepository.existsByUserIdAndBadgeId(userId, badge.getId())) {
                continue;
            }
            UserBadgeEntity earned = new UserBadgeEntity();
            earned.setUserId(userId);
            earned.setBadgeId(badge.getId());
            earned.setAwardedAt(now);
            userBadgeRepository.save(earned);
            awardedXp += Math.max(0, badge.getXpReward());
        }
        return awardedXp;
    }

    private boolean isEligible(
            BadgeEntity badge,
            int totalXp,
            int streakDays,
            long lessonsCount,
            long challengesCount,
            long quizzesPassedCount,
            int quizScorePct) {
        if (badge.getCriteriaType() == null) {
            return false;
        }
        int threshold = badge.getThresholdValue();
        return switch (badge.getCriteriaType()) {
            case "LESSONS_COMPLETED" -> lessonsCount >= threshold;
            case "CHALLENGES_SOLVED" -> challengesCount >= threshold;
            case "QUIZZES_PASSED" -> quizzesPassedCount >= threshold;
            case "QUIZ_SCORE_PCT" -> quizScorePct >= threshold;
            case "STREAK_DAYS" -> streakDays >= threshold;
            case "TOTAL_XP" -> totalXp >= threshold;
            default -> false;
        };
    }
}
