package com.algoviz.practice.repository;

import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.practice.domain.ChallengeDifficulty;
import com.algoviz.practice.domain.CodingChallengeEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CodingChallengeRepository extends JpaRepository<CodingChallengeEntity, UUID> {

    boolean existsBySlug(String slug);

    Optional<CodingChallengeEntity> findBySlug(String slug);

    Optional<CodingChallengeEntity> findBySlugAndStatus(String slug, PublishStatus status);

    Optional<CodingChallengeEntity> findByIdAndStatus(UUID id, PublishStatus status);

    long countByStatus(PublishStatus status);

    List<CodingChallengeEntity> findByTopicIdAndStatus(UUID topicId, PublishStatus status);

    @Query("""
            SELECT c FROM CodingChallengeEntity c
            WHERE c.status = com.algoviz.learning.domain.PublishStatus.PUBLISHED
              AND (:topicId IS NULL OR c.topicId = :topicId)
              AND (:difficulty IS NULL OR c.difficulty = :difficulty)
            """)
    Page<CodingChallengeEntity> findPublishedFiltered(
            @Param("topicId") UUID topicId,
            @Param("difficulty") ChallengeDifficulty difficulty,
            Pageable pageable);
}
