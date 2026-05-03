package com.excellia.wallet.repository;

import com.excellia.wallet.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BudgetRepository extends JpaRepository<Budget, UUID> {

    List<Budget> findByUserIdAndMonth(UUID userId, String month);

    Optional<Budget> findByUserIdAndCategoryIdAndMonth(UUID userId, UUID categoryId, String month);

    List<Budget> findByUserId(UUID userId);
}
