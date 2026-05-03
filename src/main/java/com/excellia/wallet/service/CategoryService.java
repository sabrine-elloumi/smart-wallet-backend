package com.excellia.wallet.service;

import com.excellia.wallet.dto.CategoryRequest;
import com.excellia.wallet.entity.Budget;
import com.excellia.wallet.entity.Category;
import com.excellia.wallet.entity.Transaction;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.exception.BusinessException;
import com.excellia.wallet.exception.ResourceNotFoundException;
import com.excellia.wallet.repository.BudgetRepository;
import com.excellia.wallet.repository.CategoryRepository;
import com.excellia.wallet.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;

    public List<Category> getAllAvailableForUser(UUID userId) {
        List<Category> systemCategories = categoryRepository.findByIsSystemTrue();
        List<Category> userCategories = categoryRepository.findByUserId(userId);

        systemCategories.addAll(userCategories);
        return systemCategories;
    }

    public List<Category> getUserCategories(UUID userId) {
        return categoryRepository.findByUserId(userId);
    }

    public Category findById(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Catégorie non trouvée : " + id));
    }

    public Category findByName(String name) {
        return categoryRepository.findByIsSystemTrue().stream()
                .filter(c -> c.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Catégorie système non trouvée : " + name));
    }

    public Category findByNameOrDefault(String name) {
        return categoryRepository.findByIsSystemTrue().stream()
                .filter(c -> c.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElseGet(() -> categoryRepository.findByIsSystemTrue().stream()
                        .filter(c -> c.getName().equalsIgnoreCase("Autre"))
                        .findFirst()
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Catégorie par défaut 'Autre' non trouvée")));
    }

    public Map<UUID, Category> getAllAsMap() {
        return categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getId, c -> c));
    }

    @Transactional
    public Category createCategory(User user, CategoryRequest request) {
        // Vérifier que le nom n'est pas déjà utilisé par cet utilisateur
        boolean nameTaken = getAllAvailableForUser(user.getId()).stream()
                .anyMatch(c -> c.getName().equalsIgnoreCase(request.getName().trim()));
        if (nameTaken) {
            throw new BusinessException("Une catégorie avec ce nom existe déjà");
        }

        Category category = Category.builder()
                .name(request.getName().trim())
                .icon(request.getIcon() != null ? request.getIcon() : "category")
                .color(request.getColor() != null ? request.getColor() : "#6B7280")
                .isSystem(false)
                .userId(user.getId())
                .build();

        return categoryRepository.save(category);
    }

    @Transactional
    public Category updateCategory(User user, UUID id, CategoryRequest request) {
        Category category = findById(id);

        if (Boolean.TRUE.equals(category.getIsSystem())) {
            throw new BusinessException(
                    "Les catégories système ne peuvent pas être modifiées");
        }

        if (category.getUserId() == null || !category.getUserId().equals(user.getId())) {
            throw new ResourceNotFoundException("Catégorie non trouvée");
        }

        // Vérifier l'unicité du nom (sauf pour cette catégorie elle-même)
        boolean nameTaken = getAllAvailableForUser(user.getId()).stream()
                .filter(c -> !c.getId().equals(id))
                .anyMatch(c -> c.getName().equalsIgnoreCase(request.getName().trim()));
        if (nameTaken) {
            throw new BusinessException("Une catégorie avec ce nom existe déjà");
        }

        category.setName(request.getName().trim());
        if (request.getIcon() != null) category.setIcon(request.getIcon());
        if (request.getColor() != null) category.setColor(request.getColor());

        return categoryRepository.save(category);
    }

    @Transactional
    public Category createSystemCategory(CategoryRequest request) {
        boolean exists = categoryRepository.findByIsSystemTrue().stream()
                .anyMatch(c -> c.getName().equalsIgnoreCase(request.getName().trim()));
        if (exists) {
            throw new BusinessException("Une catégorie système avec ce nom existe déjà");
        }
        Category category = Category.builder()
                .name(request.getName().trim())
                .icon(request.getIcon() != null ? request.getIcon() : "category")
                .color(request.getColor() != null ? request.getColor() : "#6B7280")
                .isSystem(true)
                .userId(null)
                .build();
        return categoryRepository.save(category);
    }

    @Transactional
    public Category updateSystemCategory(UUID id, CategoryRequest request) {
        Category category = findById(id);
        if (!Boolean.TRUE.equals(category.getIsSystem())) {
            throw new BusinessException("Cette catégorie n'est pas une catégorie système");
        }
        boolean nameTaken = categoryRepository.findByIsSystemTrue().stream()
                .filter(c -> !c.getId().equals(id))
                .anyMatch(c -> c.getName().equalsIgnoreCase(request.getName().trim()));
        if (nameTaken) {
            throw new BusinessException("Une catégorie système avec ce nom existe déjà");
        }
        category.setName(request.getName().trim());
        if (request.getIcon() != null) category.setIcon(request.getIcon());
        if (request.getColor() != null) category.setColor(request.getColor());
        return categoryRepository.save(category);
    }

    @Transactional
    public void deleteSystemCategory(UUID id) {
        Category category = findById(id);
        if (!Boolean.TRUE.equals(category.getIsSystem())) {
            throw new BusinessException("Cette catégorie n'est pas une catégorie système");
        }
        if ("Autre".equalsIgnoreCase(category.getName())) {
            throw new BusinessException("La catégorie 'Autre' ne peut pas être supprimée (fallback)");
        }

        Category fallback = findByName("Autre");

        List<Transaction> transactions = transactionRepository.findAll().stream()
                .filter(t -> t.getCategoryId().equals(id))
                .collect(Collectors.toList());
        for (Transaction t : transactions) {
            t.setCategoryId(fallback.getId());
        }
        if (!transactions.isEmpty()) {
            transactionRepository.saveAll(transactions);
        }

        List<Budget> budgets = budgetRepository.findAll().stream()
                .filter(b -> b.getCategoryId().equals(id))
                .collect(Collectors.toList());
        for (Budget b : budgets) {
            b.setCategoryId(fallback.getId());
        }
        if (!budgets.isEmpty()) {
            budgetRepository.saveAll(budgets);
        }

        categoryRepository.delete(category);
    }

    @Transactional
    public void deleteCategory(User user, UUID id) {
        Category category = findById(id);

        if (Boolean.TRUE.equals(category.getIsSystem())) {
            throw new BusinessException(
                    "Les catégories système ne peuvent pas être supprimées");
        }

        if (category.getUserId() == null || !category.getUserId().equals(user.getId())) {
            throw new ResourceNotFoundException("Catégorie non trouvée");
        }

        // Réaffecter les transactions et budgets utilisant cette catégorie à "Autre"
        Category fallback = findByName("Autre");

        // Récupérer toutes les transactions de l'utilisateur dans cette catégorie
        List<Transaction> transactions = transactionRepository
                .findByUserIdOrderByTransactionDateDesc(
                        user.getId(),
                        org.springframework.data.domain.Pageable.unpaged())
                .stream()
                .filter(t -> t.getCategoryId().equals(id))
                .collect(Collectors.toList());

        for (Transaction t : transactions) {
            t.setCategoryId(fallback.getId());
        }
        if (!transactions.isEmpty()) {
            transactionRepository.saveAll(transactions);
        }

        // Réaffecter les budgets
        List<Budget> budgets = budgetRepository.findByUserId(user.getId()).stream()
                .filter(b -> b.getCategoryId().equals(id))
                .collect(Collectors.toList());

        for (Budget b : budgets) {
            b.setCategoryId(fallback.getId());
        }
        if (!budgets.isEmpty()) {
            budgetRepository.saveAll(budgets);
        }

        categoryRepository.delete(category);
    }
}
