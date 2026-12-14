package com.algoviz.learning.repository;

import com.algoviz.learning.domain.CourseDifficulty;
import com.algoviz.learning.domain.CourseEntity;
import com.algoviz.learning.domain.PublishStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<CourseEntity, UUID> {

    boolean existsBySlug(String slug);

    Optional<CourseEntity> findBySlug(String slug);

    Optional<CourseEntity> findBySlugAndStatus(String slug, PublishStatus status);

    Page<CourseEntity> findByStatus(PublishStatus status, Pageable pageable);

    Page<CourseEntity> findByStatusAndDifficulty(PublishStatus status, CourseDifficulty difficulty, Pageable pageable);

    long countByStatus(PublishStatus status);
}
