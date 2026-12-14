package com.olaaw.wardrobefit.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecommendationHistoryRepository extends JpaRepository<RecommendationHistoryEntity, Long> {
    List<RecommendationHistoryEntity> findAllByOrderByCreatedAtDesc();
}
