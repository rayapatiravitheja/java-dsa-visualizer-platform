package com.algoviz.gamification.repository;

import com.algoviz.gamification.domain.UserGamificationStatsEntity;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserGamificationStatsRepository extends JpaRepository<UserGamificationStatsEntity, UUID> {

    Page<UserGamificationStatsEntity> findAllByOrderByTotalXpDesc(Pageable pageable);
}
