package com.excellia.wallet.service;

import com.excellia.wallet.dto.*;
import com.excellia.wallet.entity.Category;
import com.excellia.wallet.entity.Transaction;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final TransactionRepository transactionRepository;
    private final CategoryService categoryService;
    private final StatisticsService statisticsService;
    private final AlertService alertService;
    private final BudgetService budgetService;
    private final RecommendationService recommendationService;
    private final NotificationService notificationService;

    public DashboardDto getDashboard(User user) {
        YearMonth currentMonth = YearMonth.now();
        LocalDateTime monthStart = currentMonth.atDay(1).atStartOfDay();
        LocalDateTime monthEnd = currentMonth.atEndOfMonth().atTime(23, 59, 59);

        BigDecimal expenses = nullSafe(transactionRepository.sumTotalExpensesByPeriod(user.getId(), monthStart, monthEnd));
        BigDecimal income = nullSafe(transactionRepository.sumTotalIncomeByPeriod(user.getId(), monthStart, monthEnd));
        BigDecimal balance = income.subtract(expenses);

        YearMonth prevMonth = currentMonth.minusMonths(1);
        LocalDateTime prevStart = prevMonth.atDay(1).atStartOfDay();
        LocalDateTime prevEnd = prevMonth.atEndOfMonth().atTime(23, 59, 59);
        BigDecimal prevExpenses = nullSafe(transactionRepository.sumTotalExpensesByPeriod(user.getId(), prevStart, prevEnd));

        BigDecimal comparedExp = prevExpenses.compareTo(BigDecimal.ZERO) > 0
                ? expenses.subtract(prevExpenses)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(prevExpenses, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        Map<UUID, Category> categories = categoryService.getAllAsMap();

        List<Transaction> monthTransactions = transactionRepository
                .findByUserIdOrderByTransactionDateDesc(user.getId(), org.springframework.data.domain.Pageable.unpaged())
                .stream()
                .filter(t -> !t.getTransactionDate().isBefore(monthStart) && !t.getTransactionDate().isAfter(monthEnd))
                .toList();

        Map<UUID, BigDecimal> byCat = monthTransactions.stream()
                .filter(t -> "EXPENSE".equals(t.getType()))
                .collect(Collectors.groupingBy(
                        Transaction::getCategoryId,
                        Collectors.mapping(Transaction::getAmount,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));

        final BigDecimal totalExp = expenses;
        List<DashboardDto.CategoryBreakdown> breakdown = byCat.entrySet().stream()
                .map(e -> {
                    Category c = categories.get(e.getKey());
                    double pct = totalExp.compareTo(BigDecimal.ZERO) > 0
                            ? e.getValue().multiply(BigDecimal.valueOf(100))
                                .divide(totalExp, 2, RoundingMode.HALF_UP).doubleValue()
                            : 0.0;
                    return DashboardDto.CategoryBreakdown.builder()
                            .category(c != null ? c.getName() : "Autre")
                            .icon(c != null ? c.getIcon() : null)
                            .color(c != null ? c.getColor() : null)
                            .amount(e.getValue())
                            .percentage(pct)
                            .build();
                })
                .sorted((a, b) -> b.getAmount().compareTo(a.getAmount()))
                .limit(5)
                .collect(Collectors.toList());

        List<DashboardDto.MonthlyEvolution> evolution = statisticsService.getEvolution(user, 6);

        DashboardDto.Prediction prediction = buildPrediction(evolution);

        List<AlertDto> recentAlerts = alertService.getRecentAlerts(user, 5);

        List<BudgetDto> activeBudgets = budgetService.getUserBudgets(user, currentMonth.toString());

        List<RecommendationDto> topRecs = recommendationService.getActiveRecommendations(user).stream()
                .limit(3)
                .collect(Collectors.toList());

        List<TransactionDto> lastTransactions = transactionRepository
                .findByUserIdOrderByTransactionDateDesc(user.getId(), PageRequest.of(0, 5))
                .stream()
                .map(t -> TransactionDto.fromEntity(t, categories.get(t.getCategoryId())))
                .collect(Collectors.toList());

        long unread = notificationService.countUnread(user.getId());

        return DashboardDto.builder()
                .balance(balance)
                .income(income)
                .expenses(expenses)
                .comparedToLastMonthExpenses(comparedExp)
                .byCategory(breakdown)
                .evolution(evolution)
                .prediction(prediction)
                .recentAlerts(recentAlerts)
                .activeBudgets(activeBudgets)
                .topRecommendations(topRecs)
                .lastTransactions(lastTransactions)
                .unreadNotifications(unread)
                .build();
    }

    private DashboardDto.Prediction buildPrediction(List<DashboardDto.MonthlyEvolution> evolution) {
        List<BigDecimal> nonZeroMonths = evolution.stream()
                .map(DashboardDto.MonthlyEvolution::getExpenses)
                .filter(v -> v.compareTo(BigDecimal.ZERO) > 0)
                .toList();

        if (nonZeroMonths.isEmpty()) {
            return DashboardDto.Prediction.builder()
                    .nextMonthTotal(BigDecimal.ZERO)
                    .trend("stable")
                    .trendPercentage(0.0)
                    .confidence(0.0)
                    .build();
        }

        // Prédiction : moyenne des mois non vides (max 3 derniers)
        List<BigDecimal> sample = nonZeroMonths.size() > 3
                ? nonZeroMonths.subList(nonZeroMonths.size() - 3, nonZeroMonths.size())
                : nonZeroMonths;

        BigDecimal sum = sample.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal prediction = sum.divide(BigDecimal.valueOf(sample.size()), 2, RoundingMode.HALF_UP);

        // Tendance : comparer les 2 derniers mois non vides
        String trend = "stable";
        double trendPct = 0.0;
        if (nonZeroMonths.size() >= 2) {
            BigDecimal last = nonZeroMonths.get(nonZeroMonths.size() - 1);
            BigDecimal previous = nonZeroMonths.get(nonZeroMonths.size() - 2);
            if (previous.compareTo(BigDecimal.ZERO) > 0) {
                trendPct = last.subtract(previous).multiply(BigDecimal.valueOf(100))
                        .divide(previous, 2, RoundingMode.HALF_UP).doubleValue();
                if (trendPct > 5) trend = "hausse";
                else if (trendPct < -5) trend = "baisse";
            }
        }

        // Confiance dynamique selon le volume de données
        double confidence;
        if (nonZeroMonths.size() >= 6) {
            confidence = 0.90;
        } else if (nonZeroMonths.size() >= 4) {
            confidence = 0.80;
        } else if (nonZeroMonths.size() >= 3) {
            confidence = 0.70;
        } else if (nonZeroMonths.size() >= 2) {
            confidence = 0.55;
        } else {
            // Un seul mois de données : basse confiance
            confidence = 0.40;
        }

        return DashboardDto.Prediction.builder()
                .nextMonthTotal(prediction)
                .trend(trend)
                .trendPercentage(trendPct)
                .confidence(confidence)
                .build();
    }

    private BigDecimal nullSafe(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }
}
