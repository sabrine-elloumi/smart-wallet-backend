package com.excellia.wallet.repository;

import com.excellia.wallet.entity.Recommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface RecommendationRepository extends JpaRepository<Recommendation, UUID> {

    List<Recommendation> findByUserIdAndStatusOrderByCreatedAtDesc(UUID userId, String status);

    List<Recommendation> findByUserIdOrderByCreatedAtDesc(UUID userId);

    long countByUserIdAndStatus(UUID userId, String status);

    List<Recommendation> findByUserIdAndTypeAndCreatedAtAfter(
            UUID userId, String type, LocalDateTime after);
}
