package com.algoviz.practice.repository;

import com.algoviz.practice.domain.QuizQuestionEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

public interface QuizQuestionRepository extends JpaRepository<QuizQuestionEntity, UUID> {

    List<QuizQuestionEntity> findByQuizIdOrderByOrdinalAsc(UUID quizId);

    @Modifying
    void deleteByQuizId(UUID quizId);
}
