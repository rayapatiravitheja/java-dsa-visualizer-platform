package com.algoviz.ai.repository;

import com.algoviz.ai.domain.AiProviderUsed;
import com.algoviz.ai.domain.AiUsageLogEntity;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiUsageLogRepository extends JpaRepository<AiUsageLogEntity, UUID> {

    long countByCreatedAtAfter(Instant since);

    long countByProviderUsedAndCreatedAtAfter(AiProviderUsed providerUsed, Instant since);
}
