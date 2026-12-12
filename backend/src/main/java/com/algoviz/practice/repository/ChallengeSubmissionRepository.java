package com.algoviz.practice.repository;

import com.algoviz.practice.domain.ChallengeSubmissionEntity;
import com.algoviz.practice.domain.SubmissionVerdict;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChallengeSubmissionRepository extends JpaRepository<ChallengeSubmissionEntity, UUID> {

    Optional<ChallengeSubmissionEntity> findByExecutionJobId(UUID executionJobId);

    Page<ChallengeSubmissionEntity> findByUserIdAndChallengeIdOrderBySubmittedAtDesc(
            UUID userId, UUID challengeId, Pageable pageable);

    List<ChallengeSubmissionEntity> findTop10ByUserIdOrderBySubmittedAtDesc(UUID userId);

    @Query("SELECT DISTINCT s.challengeId FROM ChallengeSubmissionEntity s WHERE s.userId = :userId AND s.verdict = :verdict")
    List<UUID> findDistinctChallengeIdsByUserIdAndVerdict(
            @Param("userId") UUID userId, @Param("verdict") SubmissionVerdict verdict);

    long countByVerdict(SubmissionVerdict verdict);
}
