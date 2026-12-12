package com.algoviz.practice.repository;

import com.algoviz.practice.domain.QuizAttemptEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface QuizAttemptRepository extends JpaRepository<QuizAttemptEntity, UUID> {

    Page<QuizAttemptEntity> findByUserIdAndQuizIdOrderBySubmittedAtDesc(UUID userId, UUID quizId, Pageable pageable);

    List<QuizAttemptEntity> findByUserIdAndQuizIdIn(UUID userId, List<UUID> quizIds);

    List<QuizAttemptEntity> findTop10ByUserIdOrderBySubmittedAtDesc(UUID userId);

    long countByUserIdAndPassedTrue(UUID userId);

    @Query("SELECT AVG(a.scorePct) FROM QuizAttemptEntity a")
    Double findAverageScorePct();
}
