package com.algoviz.ai.repository;

import com.algoviz.ai.domain.AiQuotaConfigEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiQuotaConfigRepository extends JpaRepository<AiQuotaConfigEntity, UUID> {

    Optional<AiQuotaConfigEntity> findByConfigKey(String configKey);
}
