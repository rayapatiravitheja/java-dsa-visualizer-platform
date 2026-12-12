package com.algoviz.learning.repository;

import com.algoviz.learning.domain.PublishStatus;
import com.algoviz.learning.domain.TopicEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicRepository extends JpaRepository<TopicEntity, UUID> {

    boolean existsBySlug(String slug);

    Optional<TopicEntity> findBySlug(String slug);

    List<TopicEntity> findByCourseIdAndStatusOrderBySortOrderAsc(UUID courseId, PublishStatus status);

    List<TopicEntity> findByCourseIdOrderBySortOrderAsc(UUID courseId);

    List<TopicEntity> findByStatusOrderBySortOrderAsc(PublishStatus status);
}
