package com.excellia.wallet.repository;

import com.excellia.wallet.entity.ProfileRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProfileRecommendationRepository extends JpaRepository<ProfileRecommendation, Long> {
    
    Optional<ProfileRecommendation> findByProfil(String profil);
}