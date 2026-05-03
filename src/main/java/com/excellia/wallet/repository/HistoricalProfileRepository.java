package com.excellia.wallet.repository;

import com.excellia.wallet.entity.HistoricalProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HistoricalProfileRepository extends JpaRepository<HistoricalProfile, String> {
    
    List<HistoricalProfile> findByProfil(String profil);
    
    Page<HistoricalProfile> findAll(Pageable pageable);
    
    @Query("SELECT h.profil, COUNT(h) FROM HistoricalProfile h GROUP BY h.profil")
    List<Object[]> countByProfil();
}