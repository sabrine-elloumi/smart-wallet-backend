package com.excellia.wallet.repository;

import com.excellia.wallet.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CategoryRepository extends JpaRepository<Category, UUID> {

    List<Category> findByIsSystemTrue();

    List<Category> findByUserId(UUID userId);

    boolean existsByNameAndIsSystemTrue(String name);
}
