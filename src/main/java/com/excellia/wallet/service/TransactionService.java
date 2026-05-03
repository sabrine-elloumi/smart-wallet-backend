package com.excellia.wallet.service;

import com.excellia.wallet.dto.TransactionDto;
import com.excellia.wallet.dto.TransactionRequest;
import com.excellia.wallet.entity.*;
import com.excellia.wallet.exception.ResourceNotFoundException;
import com.excellia.wallet.repository.BudgetRepository;
import com.excellia.wallet.repository.CategoryCorrectionRepository;
import com.excellia.wallet.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final BudgetRepository budgetRepository;
    private final CategoryCorrectionRepository categoryCorrectionRepository;
    private final CategoryService categoryService;
    private final AiClientService aiClientService;
    private final AlertService alertService;
    private final AuditService auditService;

    @Transactional
    public TransactionDto addTransaction(User user, TransactionRequest request) {
        Category category;
        BigDecimal aiConfidence = null;
        String aiPredictedCategory = null;

        if (request.getCategoryId() != null && !request.getCategoryId().isEmpty()) {
            category = categoryService.findById(UUID.fromString(request.getCategoryId()));
        } else if ("INCOME".equals(request.getType())) {
            category = categoryService.findByName("Revenu");
        } else {
            AiClientService.CategorizationResult result = aiClientService.categorize(
                    request.getDescription(), request.getAmount());

            aiPredictedCategory = result.getCategory();
            aiConfidence = BigDecimal.valueOf(result.getConfidence());

            category = categoryService.findByNameOrDefault(result.getCategory());
            log.info("Catégorie auto : {} (confiance: {})",
                    category.getName(), result.getConfidence());
        }

        LocalDateTime txDate = request.getTransactionDate() != null
                ? request.getTransactionDate()
                : LocalDateTime.now();

        Transaction transaction = Transaction.builder()
                .userId(user.getId())
                .amount(request.getAmount())
                .description(request.getDescription())
                .categoryId(category.getId())
                .type(request.getType())
                .transactionDate(txDate)
                .aiConfidence(aiConfidence)
                .aiPredictedCategory(aiPredictedCategory)
                .isAnomaly(false)
                .isRecurring(false)
                .build();

        Transaction saved = transactionRepository.save(transaction);

        if ("EXPENSE".equals(request.getType())) {
            checkAnomaly(user, saved, category);
            updateBudgetSpent(user.getId(), category.getId(), txDate);
        }

        auditService.log(user.getId(), "CREATE", "Transaction", saved.getId().toString(),
                "Ajout transaction: " + request.getDescription());

        return TransactionDto.fromEntity(saved, category);
    }

    private void checkAnomaly(User user, Transaction transaction, Category category) {
        try {
            YearMonth currentYm = YearMonth.now();
            LocalDateTime start = currentYm.minusMonths(3).atDay(1).atStartOfDay();
            LocalDateTime end = currentYm.atEndOfMonth().atTime(23, 59, 59);

            BigDecimal totalInCategory = transactionRepository.sumExpensesByCategoryAndPeriod(
                    user.getId(), category.getId(), start, end);

            if (totalInCategory != null && totalInCategory.compareTo(BigDecimal.ZERO) > 0) {
                long count = transactionRepository.findByUserIdAndCategoryIdAndTransactionDateBetween(
                        user.getId(), category.getId(), start, end).size();
                if (count > 2) {
                    BigDecimal avg = totalInCategory.divide(
                            BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
                    BigDecimal threshold = avg.multiply(BigDecimal.valueOf(3));

                    if (transaction.getAmount().compareTo(threshold) > 0) {
                        String reason = String.format(
                                "Dépense anormale: %s TND en %s (moyenne: %s TND)",
                                transaction.getAmount(), category.getName(), avg);
                        transaction.setIsAnomaly(true);
                        transactionRepository.save(transaction);

                        alertService.createAnomalyAlert(
                                user.getId(), transaction.getId(), reason, "HIGH", 0.85);
                        log.warn("Anomalie détectée: {}", reason);
                    }
                }
            }
        } catch (Exception e) {
            log.error("Erreur détection anomalie: {}", e.getMessage());
        }
    }

    private void updateBudgetSpent(UUID userId, UUID categoryId, LocalDateTime txDate) {
        String monthKey = YearMonth.from(txDate).toString();

        Optional<Budget> budgetOpt = budgetRepository.findByUserIdAndCategoryIdAndMonth(
                userId, categoryId, monthKey);

        if (budgetOpt.isPresent()) {
            Budget budget = budgetOpt.get();
            LocalDateTime start = YearMonth.from(txDate).atDay(1).atStartOfDay();
            LocalDateTime end = YearMonth.from(txDate).atEndOfMonth().atTime(23, 59, 59);

            BigDecimal totalSpent = transactionRepository.sumExpensesByCategoryAndPeriod(
                    userId, categoryId, start, end);

            BigDecimal previousSpent = budget.getSpent();
            budget.setSpent(totalSpent);
            budgetRepository.save(budget);

            BigDecimal amount = budget.getAmount();
            if (amount.compareTo(BigDecimal.ZERO) > 0) {
                double pct = totalSpent.multiply(BigDecimal.valueOf(100))
                        .divide(amount, 2, RoundingMode.HALF_UP).doubleValue();
                double prevPct = previousSpent.multiply(BigDecimal.valueOf(100))
                        .divide(amount.compareTo(BigDecimal.ZERO) > 0 ? amount : BigDecimal.ONE,
                                2, RoundingMode.HALF_UP).doubleValue();

                if (pct >= 100 && prevPct < 100) {
                    alertService.createBudgetAlert(userId,
                            "Budget dépassé à 100% pour cette catégorie", "HIGH");
                } else if (pct >= 80 && prevPct < 80) {
                    alertService.createBudgetAlert(userId,
                            "Budget atteint 80% pour cette catégorie", "MEDIUM");
                }
            }

            log.info("Budget mis à jour : catégorie={}, dépensé={}", categoryId, totalSpent);
        }
    }

    public Page<TransactionDto> getUserTransactions(User user, Pageable pageable) {
        Map<UUID, Category> categories = categoryService.getAllAsMap();

        Page<Transaction> transactions = transactionRepository
                .findByUserIdOrderByTransactionDateDesc(user.getId(), pageable);

        return transactions.map(t -> TransactionDto.fromEntity(t, categories.get(t.getCategoryId())));
    }

    public TransactionDto getTransaction(User user, UUID id) {
        Transaction transaction = findUserTransaction(user, id);
        Category category = categoryService.findById(transaction.getCategoryId());
        return TransactionDto.fromEntity(transaction, category);
    }

    @Transactional
    public TransactionDto updateTransaction(User user, UUID id, TransactionRequest request) {
        Transaction transaction = findUserTransaction(user, id);

        transaction.setAmount(request.getAmount());
        transaction.setDescription(request.getDescription());
        transaction.setType(request.getType());
        if (request.getTransactionDate() != null) {
            transaction.setTransactionDate(request.getTransactionDate());
        }

        if (request.getCategoryId() != null && !request.getCategoryId().isEmpty()) {
            UUID newCategoryId = UUID.fromString(request.getCategoryId());
            transaction.setCategoryId(newCategoryId);
        }

        Transaction saved = transactionRepository.save(transaction);

        if ("EXPENSE".equals(transaction.getType())) {
            updateBudgetSpent(user.getId(), transaction.getCategoryId(), transaction.getTransactionDate());
        }

        auditService.log(user.getId(), "UPDATE", "Transaction", saved.getId().toString(),
                "Modification transaction");

        Category category = categoryService.findById(saved.getCategoryId());
        return TransactionDto.fromEntity(saved, category);
    }

    @Transactional
    public TransactionDto correctCategory(User user, UUID id, String newCategoryId) {
        Transaction transaction = findUserTransaction(user, id);
        Category oldCategory = categoryService.findById(transaction.getCategoryId());
        Category newCategory = categoryService.findById(UUID.fromString(newCategoryId));

        CategoryCorrection correction = CategoryCorrection.builder()
                .transactionId(transaction.getId())
                .userId(user.getId())
                .description(transaction.getDescription())
                .aiPrediction(transaction.getAiPredictedCategory() != null
                        ? transaction.getAiPredictedCategory()
                        : oldCategory.getName())
                .userCorrection(newCategory.getName())
                .aiConfidence(transaction.getAiConfidence())
                .usedForTraining(false)
                .build();
        categoryCorrectionRepository.save(correction);

        UUID oldCatId = transaction.getCategoryId();
        transaction.setCategoryId(newCategory.getId());
        Transaction saved = transactionRepository.save(transaction);

        if ("EXPENSE".equals(transaction.getType())) {
            updateBudgetSpent(user.getId(), oldCatId, transaction.getTransactionDate());
            updateBudgetSpent(user.getId(), newCategory.getId(), transaction.getTransactionDate());
        }

        auditService.log(user.getId(), "CORRECT_CATEGORY", "Transaction", saved.getId().toString(),
                "Correction catégorie: " + oldCategory.getName() + " -> " + newCategory.getName());

        return TransactionDto.fromEntity(saved, newCategory);
    }

    @Transactional
    public void deleteTransaction(User user, UUID id) {
        Transaction transaction = findUserTransaction(user, id);

        UUID categoryId = transaction.getCategoryId();
        LocalDateTime txDate = transaction.getTransactionDate();

        transactionRepository.delete(transaction);

        if ("EXPENSE".equals(transaction.getType())) {
            updateBudgetSpent(user.getId(), categoryId, txDate);
        }

        auditService.log(user.getId(), "DELETE", "Transaction", id.toString(),
                "Suppression transaction");
    }

    private Transaction findUserTransaction(User user, UUID id) {
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction non trouvée"));

        if (!transaction.getUserId().equals(user.getId())) {
            throw new ResourceNotFoundException("Transaction non trouvée");
        }
        return transaction;
    }
}
