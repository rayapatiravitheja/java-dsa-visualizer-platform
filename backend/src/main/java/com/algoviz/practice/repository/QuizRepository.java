package com.algoviz.practice.repository;

import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.practice.domain.QuizEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizRepository extends JpaRepository<QuizEntity, UUID> {

    boolean existsBySlug(String slug);

    Optional<QuizEntity> findBySlug(String slug);

    Optional<QuizEntity> findBySlugAndStatus(String slug, PublishStatus status);

    List<QuizEntity> findByTopicIdAndStatus(UUID topicId, PublishStatus status);
}
