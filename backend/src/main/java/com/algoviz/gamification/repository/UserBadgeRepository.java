package com.algoviz.gamification.repository;

import com.algoviz.gamification.domain.UserBadgeEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserBadgeRepository extends JpaRepository<UserBadgeEntity, UUID> {

    List<UserBadgeEntity> findByUserIdOrderByAwardedAtDesc(UUID userId);

    boolean existsByUserIdAndBadgeId(UUID userId, UUID badgeId);
}
