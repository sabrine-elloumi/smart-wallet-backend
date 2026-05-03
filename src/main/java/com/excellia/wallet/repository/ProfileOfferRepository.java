package com.excellia.wallet.repository;

import com.excellia.wallet.entity.ProfileOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProfileOfferRepository extends JpaRepository<ProfileOffer, String> {
    
    Optional<ProfileOffer> findByProfil(String profil);
}