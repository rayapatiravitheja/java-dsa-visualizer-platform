package com.algoviz.gamification.seed;

import com.algoviz.gamification.domain.BadgeEntity;
import com.algoviz.gamification.repository.BadgeRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("!test")
@Order(3)
public class GamificationSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(GamificationSeedRunner.class);

    private record BadgeSeed(
            String code, String name, String description, String criteriaType, int thresholdValue, int xpReward) {}

    private static final List<BadgeSeed> SEED_BADGES = List.of(
            new BadgeSeed(
                    "FIRST_LESSON",
                    "First Byte Mastered",
                    "Complete your first published Java DSA lesson.",
                    "LESSONS_COMPLETED",
                    1,
                    25),
            new BadgeSeed(
                    "CURRICULUM_EXPLORER",
                    "Curriculum Explorer",
                    "Complete at least 3 published Java DSA lessons.",
                    "LESSONS_COMPLETED",
                    3,
                    50),
            new BadgeSeed(
                    "FIRST_CHALLENGE",
                    "Sandbox Solver",
                    "Earn an Accepted verdict on your first coding challenge.",
                    "CHALLENGES_SOLVED",
                    1,
                    50),
            new BadgeSeed(
                    "ASSESSMENT_ACE",
                    "Quiz Achiever",
                    "Pass a topic MCQ assessment above threshold.",
                    "QUIZZES_PASSED",
                    1,
                    40),
            new BadgeSeed(
                    "PERFECT_QUIZ",
                    "100% Concept Lock",
                    "Achieve a 100% score on any topic MCQ assessment.",
                    "QUIZ_SCORE_PCT",
                    100,
                    60),
            new BadgeSeed(
                    "STREAK_3_DAYS",
                    "3-Day Momentum",
                    "Maintain a 3-day consecutive UTC study streak.",
                    "STREAK_DAYS",
                    3,
                    50),
            new BadgeSeed(
                    "STREAK_7_DAYS",
                    "7-Day DSA Habit",
                    "Maintain a 7-day consecutive UTC study streak.",
                    "STREAK_DAYS",
                    7,
                    100),
            new BadgeSeed(
                    "XP_250",
                    "Rising Algorithmist",
                    "Accumulate at least 250 total XP across lessons, quizzes, and challenges.",
                    "TOTAL_XP",
                    250,
                    50));

    private final BadgeRepository badgeRepository;

    public GamificationSeedRunner(BadgeRepository badgeRepository) {
        this.badgeRepository = badgeRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (BadgeSeed seed : SEED_BADGES) {
            BadgeEntity entity = badgeRepository.findByCode(seed.code()).orElseGet(BadgeEntity::new);
            entity.setCode(seed.code());
            entity.setName(seed.name());
            entity.setDescription(seed.description());
            entity.setCriteriaType(seed.criteriaType());
            entity.setThresholdValue(seed.thresholdValue());
            entity.setXpReward(seed.xpReward());
            badgeRepository.save(entity);
        }
        log.info("Idempotent achievement badges seeded ({} definitions)", SEED_BADGES.size());
    }
}
