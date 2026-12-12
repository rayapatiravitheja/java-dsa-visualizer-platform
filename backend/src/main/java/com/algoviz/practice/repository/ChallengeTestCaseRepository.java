package com.algoviz.practice.repository;

import com.algoviz.practice.domain.ChallengeTestCaseEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

public interface ChallengeTestCaseRepository extends JpaRepository<ChallengeTestCaseEntity, UUID> {

    List<ChallengeTestCaseEntity> findByChallengeIdOrderByOrdinalAsc(UUID challengeId);

    List<ChallengeTestCaseEntity> findByChallengeIdAndHiddenFalseOrderByOrdinalAsc(UUID challengeId);

    long countByChallengeIdAndHiddenFalse(UUID challengeId);

    long countByChallengeId(UUID challengeId);

    @Modifying
    void deleteByChallengeId(UUID challengeId);
}
