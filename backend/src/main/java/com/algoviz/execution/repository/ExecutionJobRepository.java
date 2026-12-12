package com.algoviz.execution.repository;

import com.algoviz.execution.domain.ExecutionJobEntity;
import com.algoviz.execution.domain.ExecutionStatus;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExecutionJobRepository extends JpaRepository<ExecutionJobEntity, UUID> {

    long countByStatus(ExecutionStatus status);
}
