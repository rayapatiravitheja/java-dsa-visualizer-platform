package com.algoviz.gamification.seed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algoviz.gamification.domain.BadgeEntity;
import com.algoviz.gamification.repository.BadgeRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;

class GamificationSeedRunnerTest {

    @Test
    void seedsEightCuratedAchievementBadgesIdempotently() {
        BadgeRepository badgeRepository = mock(BadgeRepository.class);
        when(badgeRepository.findByCode(any())).thenReturn(Optional.empty());
        when(badgeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        GamificationSeedRunner runner = new GamificationSeedRunner(badgeRepository);
        runner.run(new DefaultApplicationArguments());

        ArgumentCaptor<BadgeEntity> badgeCaptor = ArgumentCaptor.forClass(BadgeEntity.class);
        verify(badgeRepository, times(8)).save(badgeCaptor.capture());

        assertThat(badgeCaptor.getAllValues())
                .extracting(BadgeEntity::getCode)
                .containsExactlyInAnyOrder(
                        "FIRST_LESSON",
                        "CURRICULUM_EXPLORER",
                        "FIRST_CHALLENGE",
                        "ASSESSMENT_ACE",
                        "PERFECT_QUIZ",
                        "STREAK_3_DAYS",
                        "STREAK_7_DAYS",
                        "XP_250");
    }
}
