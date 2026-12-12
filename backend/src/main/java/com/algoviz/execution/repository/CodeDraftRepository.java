package com.algoviz.execution.repository;

import com.algoviz.execution.domain.CodeDraftEntity;
import com.algoviz.execution.domain.DraftContextType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CodeDraftRepository extends JpaRepository<CodeDraftEntity, UUID> {

    Optional<CodeDraftEntity> findByUserIdAndContextTypeAndChallengeIdIsNull(
            UUID userId, DraftContextType contextType);

    Optional<CodeDraftEntity> findByUserIdAndContextTypeAndChallengeId(
            UUID userId, DraftContextType contextType, UUID challengeId);
}
