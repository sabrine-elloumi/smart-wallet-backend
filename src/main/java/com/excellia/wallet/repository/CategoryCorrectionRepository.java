package com.excellia.wallet.repository;

import com.excellia.wallet.entity.CategoryCorrection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CategoryCorrectionRepository extends JpaRepository<CategoryCorrection, UUID> {

    List<CategoryCorrection> findByUsedForTrainingFalse();

    long countByUsedForTrainingFalse();

    long countByUserId(UUID userId);
}
