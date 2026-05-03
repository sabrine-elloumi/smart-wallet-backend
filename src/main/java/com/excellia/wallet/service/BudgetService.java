package com.excellia.wallet.service;

import com.excellia.wallet.dto.BudgetDto;
import com.excellia.wallet.dto.BudgetRequest;
import com.excellia.wallet.entity.Budget;
import com.excellia.wallet.entity.Category;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.exception.BusinessException;
import com.excellia.wallet.exception.ResourceNotFoundException;
import com.excellia.wallet.repository.BudgetRepository;
import com.excellia.wallet.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final TransactionRepository transactionRepository;
    private final CategoryService categoryService;

    @Transactional
    public BudgetDto createBudget(User user, BudgetRequest request) {
        UUID categoryId = UUID.fromString(request.getCategoryId());
        Category category = categoryService.findById(categoryId);

        String month = request.getMonth() != null ? request.getMonth() : YearMonth.now().toString();

        if (budgetRepository.findByUserIdAndCategoryIdAndMonth(
                user.getId(), categoryId, month).isPresent()) {
            throw new BusinessException(
                    "Un budget existe déjà pour cette catégorie et ce mois");
        }

        YearMonth ym = YearMonth.parse(month);
        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime end = ym.atEndOfMonth().atTime(23, 59, 59);

        BigDecimal spent = transactionRepository.sumExpensesByCategoryAndPeriod(
                user.getId(), categoryId, start, end);

        Budget budget = Budget.builder()
                .userId(user.getId())
                .categoryId(categoryId)
                .amount(request.getAmount())
                .spent(spent != null ? spent : BigDecimal.ZERO)
                .period("MONTHLY")
                .month(month)
                .build();

        Budget saved = budgetRepository.save(budget);
        return BudgetDto.fromEntity(saved, category);
    }

    public List<BudgetDto> getUserBudgets(User user, String month) {
        String targetMonth = month != null ? month : YearMonth.now().toString();
        Map<UUID, Category> categories = categoryService.getAllAsMap();

        return budgetRepository.findByUserIdAndMonth(user.getId(), targetMonth).stream()
                .map(b -> BudgetDto.fromEntity(b, categories.get(b.getCategoryId())))
                .collect(Collectors.toList());
    }

    @Transactional
    public BudgetDto updateBudget(User user, UUID id, BudgetRequest request) {
        Budget budget = budgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Budget non trouvé"));

        if (!budget.getUserId().equals(user.getId())) {
            throw new ResourceNotFoundException("Budget non trouvé");
        }

        budget.setAmount(request.getAmount());
        Budget saved = budgetRepository.save(budget);

        Category category = categoryService.findById(budget.getCategoryId());
        return BudgetDto.fromEntity(saved, category);
    }

    @Transactional
    public void deleteBudget(User user, UUID id) {
        Budget budget = budgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Budget non trouvé"));

        if (!budget.getUserId().equals(user.getId())) {
            throw new ResourceNotFoundException("Budget non trouvé");
        }

        budgetRepository.delete(budget);
    }
}
