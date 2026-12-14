package com.algoviz.learning.repository;

import com.algoviz.learning.domain.RagKnowledgeChunkEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RagKnowledgeChunkRepository extends JpaRepository<RagKnowledgeChunkEntity, UUID> {

    @Modifying
    void deleteByLessonId(UUID lessonId);

    @Modifying
    void deleteByLessonIdIsNullAndAlgorithmSlug(String algorithmSlug);

    List<RagKnowledgeChunkEntity> findByLessonIdOrderByChunkIndexAsc(UUID lessonId);

    List<RagKnowledgeChunkEntity> findByAlgorithmSlugOrderByChunkIndexAsc(String algorithmSlug);

    @Query("SELECT COUNT(DISTINCT c.algorithmSlug) FROM RagKnowledgeChunkEntity c WHERE c.algorithmSlug IS NOT NULL")
    long countDistinctAlgorithmSlugs();

    @Query(
            value = """
                    SELECT * FROM rag_knowledge_chunks
                    WHERE search_vector @@ plainto_tsquery('english', :queryText)
                    ORDER BY ts_rank(search_vector, plainto_tsquery('english', :queryText)) DESC
                    LIMIT :limitCount
                    """,
            nativeQuery = true)
    List<RagKnowledgeChunkEntity> searchFullText(
            @Param("queryText") String queryText, @Param("limitCount") int limitCount);
}
