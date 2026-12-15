package com.olaaw.wardrobefit.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecommendationHistoryRepository extends JpaRepository<RecommendationHistoryEntity, Long> {
    List<RecommendationHistoryEntity> findAllByOrderByCreatedAtDesc();

    List<RecommendationHistoryEntity> findAllByVisitorIdOrderByCreatedAtDesc(String visitorId);

    Optional<RecommendationHistoryEntity> findByIdAndVisitorId(Long id, String visitorId);

    void deleteByVisitorId(String visitorId);
}
