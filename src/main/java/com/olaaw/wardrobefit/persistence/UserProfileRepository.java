package com.olaaw.wardrobefit.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserProfileRepository extends JpaRepository<UserProfileEntity, Long> {
    Optional<UserProfileEntity> findByVisitorId(String visitorId);

    void deleteByVisitorId(String visitorId);
}
