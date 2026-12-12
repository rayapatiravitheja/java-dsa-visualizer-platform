package com.algoviz.learning.repository;

import com.algoviz.learning.domain.LessonEntity;
import com.algoviz.learning.domain.PublishStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonRepository extends JpaRepository<LessonEntity, UUID> {

    boolean existsBySlug(String slug);

    Optional<LessonEntity> findBySlug(String slug);

    Optional<LessonEntity> findBySlugAndStatus(String slug, PublishStatus status);

    Optional<LessonEntity> findByIdAndStatus(UUID id, PublishStatus status);

    List<LessonEntity> findByTopicIdInAndStatusOrderBySortOrderAsc(
            Collection<UUID> topicIds, PublishStatus status);

    List<LessonEntity> findByTopicIdInOrderBySortOrderAsc(Collection<UUID> topicIds);

    List<LessonEntity> findByTopicIdAndStatusOrderBySortOrderAsc(UUID topicId, PublishStatus status);

    long countByStatus(PublishStatus status);

    List<LessonEntity> findByStatus(PublishStatus status);
}
