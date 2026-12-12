package com.algoviz.learning.repository;

import com.algoviz.learning.domain.LessonCompletionEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonCompletionRepository extends JpaRepository<LessonCompletionEntity, UUID> {

    Optional<LessonCompletionEntity> findByUserIdAndLessonId(UUID userId, UUID lessonId);

    List<LessonCompletionEntity> findByUserId(UUID userId);

    List<LessonCompletionEntity> findTop10ByUserIdOrderByCompletedAtDesc(UUID userId);

    long countByUserId(UUID userId);

    long count();
}
