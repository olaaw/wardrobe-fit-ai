package com.olaaw.wardrobefit.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WardrobeItemRepository extends JpaRepository<WardrobeItemEntity, Long> {
    List<WardrobeItemEntity> findAllByOrderByCreatedAtDesc();

    List<WardrobeItemEntity> findAllByVisitorIdOrderByCreatedAtDesc(String visitorId);

    boolean existsByIdAndVisitorId(Long id, String visitorId);

    void deleteByVisitorId(String visitorId);
}
