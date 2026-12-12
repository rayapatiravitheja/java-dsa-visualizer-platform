package com.algoviz.algorithm.repository;

import com.algoviz.algorithm.domain.AlgorithmCategory;
import com.algoviz.algorithm.domain.AlgorithmEntity;
import com.algoviz.algorithm.domain.PriorityTier;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AlgorithmRepository extends JpaRepository<AlgorithmEntity, UUID> {

    Optional<AlgorithmEntity> findBySlugAndPublishedTrue(String slug);

    Optional<AlgorithmEntity> findBySlug(String slug);

    @Query("""
            SELECT a FROM AlgorithmEntity a
            WHERE a.published = true
              AND (:category IS NULL OR a.category = :category)
              AND (:isDsLab IS NULL OR a.dsLab = :isDsLab)
              AND (:priorityTier IS NULL OR a.priorityTier = :priorityTier)
            ORDER BY a.priorityTier ASC, a.name ASC
            """)
    List<AlgorithmEntity> findPublishedFiltered(
            @Param("category") AlgorithmCategory category,
            @Param("isDsLab") Boolean isDsLab,
            @Param("priorityTier") PriorityTier priorityTier);
}
