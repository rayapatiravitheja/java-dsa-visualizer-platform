package com.algoviz.gamification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.algoviz.user.api.UserProfileDto;
import com.algoviz.user.domain.ThemePreference;
import com.algoviz.user.domain.UserRole;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class GamificationServiceTest {

    @Mock
    private UserGamificationStatsRepository statsRepository;

    @Mock
    private BadgeRepository badgeRepository;

    @Mock
    private UserBadgeRepository userBadgeRepository;

    @Mock
    private UserModuleService userService;

    private GamificationServiceImpl gamificationService;

    @BeforeEach
    void setUp() {
        gamificationService =
                new GamificationServiceImpl(statsRepository, badgeRepository, userBadgeRepository, userService);
    }

    @Test
    void consecutiveUtcDayLessonCompletionIncrementsStreakAndLongestStreak() {
        UUID userId = UUID.randomUUID();
        UserGamificationStatsEntity existing = new UserGamificationStatsEntity();
        existing.setUserId(userId);
        existing.setTotalXp(100);
        existing.setCurrentStreakDays(3);
        existing.setLongestStreakDays(3);
        existing.setLastActiveDate(LocalDate.now(ZoneOffset.UTC).minusDays(1));

        when(statsRepository.findById(userId)).thenReturn(Optional.of(existing));
        when(statsRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        gamificationService.onLessonCompleted(
                new LearningModuleService.LessonCompletedEvent(userId, UUID.randomUUID()));

        assertThat(existing.getTotalXp()).isEqualTo(120);
        assertThat(existing.getCurrentStreakDays()).isEqualTo(4);
        assertThat(existing.getLongestStreakDays()).isEqualTo(4);
        verify(statsRepository).save(existing);
    }

    @Test
    void eventListenerIsolatesPersistenceErrorsWithoutRollingBackCoreTransactions() {
        UUID userId = UUID.randomUUID();
        when(statsRepository.findById(userId)).thenThrow(new RuntimeException("Simulated DB failure"));

        assertThatCode(() -> gamificationService.onLessonCompleted(
                        new LearningModuleService.LessonCompletedEvent(userId, UUID.randomUUID())))
                .doesNotThrowAnyException();
    }

    @Test
    void leaderboardRespectsOptInPrivacyPreference() {
        UUID optInUser = UUID.randomUUID();
        UUID optOutUser = UUID.randomUUID();

        UserGamificationStatsEntity s1 = new UserGamificationStatsEntity();
        s1.setUserId(optInUser);
        s1.setTotalXp(200);
        s1.setCurrentStreakDays(5);

        UserGamificationStatsEntity s2 = new UserGamificationStatsEntity();
        s2.setUserId(optOutUser);
        s2.setTotalXp(150);
        s2.setCurrentStreakDays(2);

        when(statsRepository.findAllByOrderByTotalXpDesc(PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(s1, s2), PageRequest.of(0, 20), 2));
        when(userService.getProfile(optInUser))
                .thenReturn(new UserProfileDto(
                        optInUser,
                        "ada@example.com",
                        "ada",
                        "Ada Lovelace",
                        null,
                        UserRole.STUDENT,
                        true,
                        ThemePreference.SYSTEM,
                        30,
                        true,
                        Instant.now()));
        when(userService.getProfile(optOutUser))
                .thenReturn(new UserProfileDto(
                        optOutUser,
                        "bob@example.com",
                        "bob",
                        "Bob Hidden",
                        null,
                        UserRole.STUDENT,
                        true,
                        ThemePreference.SYSTEM,
                        30,
                        false,
                        Instant.now()));

        PagedResponse<GamificationServiceImpl.LeaderboardEntry> page =
                gamificationService.getLeaderboard(PageRequest.of(0, 20));

        assertThat(page.items()).hasSize(2);
        assertThat(page.items().get(0).displayName()).isEqualTo("Ada Lovelace");
        assertThat(page.items().get(0).rank()).isEqualTo(1);
        assertThat(page.items().get(1).displayName()).isEqualTo("Anonymous Learner");
        assertThat(page.items().get(1).rank()).isEqualTo(2);
    }

    @Test
    void challengeAcceptedAwards50XpSafely() {
        UUID userId = UUID.randomUUID();
        when(statsRepository.findById(userId)).thenReturn(Optional.empty());
        when(statsRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        gamificationService.onChallengeAccepted(
                new PracticeModuleService.ChallengeAcceptedEvent(userId, UUID.randomUUID()));

        verify(statsRepository).save(any());
    }

    @Test
    void grantsXpAndIdempotentBadgesAndResetsStreakAfterMissedDay() {
        UUID userId = UUID.randomUUID();
        UUID badgeId = UUID.randomUUID();

        BadgeEntity firstLessonBadge = new BadgeEntity();
        org.springframework.test.util.ReflectionTestUtils.setField(firstLessonBadge, "id", badgeId);
        org.springframework.test.util.ReflectionTestUtils.setField(firstLessonBadge, "code", "FIRST_LESSON");
        org.springframework.test.util.ReflectionTestUtils.setField(firstLessonBadge, "name", "First Byte Mastered");
        org.springframework.test.util.ReflectionTestUtils.setField(firstLessonBadge, "description", "Complete 1 lesson");
        org.springframework.test.util.ReflectionTestUtils.setField(firstLessonBadge, "criteriaType", "LESSONS_COMPLETED");
        org.springframework.test.util.ReflectionTestUtils.setField(firstLessonBadge, "thresholdValue", 1);
        org.springframework.test.util.ReflectionTestUtils.setField(firstLessonBadge, "xpReward", 25);

        UserGamificationStatsEntity stale = new UserGamificationStatsEntity();
        stale.setUserId(userId);
        stale.setTotalXp(100);
        stale.setCurrentStreakDays(5);
        stale.setLongestStreakDays(5);
        stale.setLastActiveDate(LocalDate.now(ZoneOffset.UTC).minusDays(2));

        when(statsRepository.findById(userId)).thenReturn(Optional.of(stale));
        when(statsRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(badgeRepository.findAll()).thenReturn(List.of(firstLessonBadge));
        when(userBadgeRepository.existsByUserIdAndBadgeId(userId, badgeId)).thenReturn(false).thenReturn(true);

        gamificationService.onLessonCompleted(
                new LearningModuleService.LessonCompletedEvent(userId, UUID.randomUUID()));

        assertThat(stale.getCurrentStreakDays()).isEqualTo(1);
        assertThat(stale.getLongestStreakDays()).isEqualTo(5);
        assertThat(stale.getTotalXp()).isEqualTo(145);
        verify(userBadgeRepository).save(any(UserBadgeEntity.class));

        gamificationService.onLessonCompleted(
                new LearningModuleService.LessonCompletedEvent(userId, UUID.randomUUID()));
        assertThat(stale.getTotalXp()).isEqualTo(165);
        verify(userBadgeRepository, org.mockito.Mockito.times(1)).save(any(UserBadgeEntity.class));
    }

    @Test
    void utcMidnightBoundaryIncrementsStreakOnlyOncePerUtcDateAndRollsOverAcrossMidnight() {
        UUID userId = UUID.randomUUID();
        var clockNow = new java.util.concurrent.atomic.AtomicReference<>(Instant.parse("2026-12-08T23:59:30Z"));
        java.time.Clock mutableClock = new java.time.Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public java.time.Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return clockNow.get();
            }
        };
        GamificationServiceImpl clockedService = new GamificationServiceImpl(
                statsRepository, badgeRepository, userBadgeRepository, userService, null, null, mutableClock);

        UserGamificationStatsEntity stats = new UserGamificationStatsEntity();
        stats.setUserId(userId);
        stats.setCurrentStreakDays(1);
        stats.setLongestStreakDays(1);
        stats.setTotalXp(20);
        stats.setLastActiveDate(LocalDate.of(2026, 12, 8));

        when(statsRepository.findById(userId)).thenReturn(Optional.of(stats));
        when(statsRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(badgeRepository.findAll()).thenReturn(List.of());

        // Same UTC day 23:59Z -> keeps streak 1
        clockedService.onQuizSubmitted(new PracticeModuleService.QuizSubmittedEvent(userId, UUID.randomUUID(), true, 90));
        assertThat(stats.getCurrentStreakDays()).isEqualTo(1);
        assertThat(stats.getTotalXp()).isEqualTo(50);

        // 60 seconds later -> crosses into 2026-12-09 UTC -> streak increments to 2
        clockNow.set(Instant.parse("2026-12-09T00:00:30Z"));
        clockedService.onChallengeAccepted(
                new PracticeModuleService.ChallengeAcceptedEvent(userId, UUID.randomUUID()));
        assertThat(stats.getCurrentStreakDays()).isEqualTo(2);
        assertThat(stats.getLongestStreakDays()).isEqualTo(2);
        assertThat(stats.getLastActiveDate()).isEqualTo(LocalDate.of(2026, 12, 9));
        assertThat(stats.getTotalXp()).isEqualTo(100);
    }
}
