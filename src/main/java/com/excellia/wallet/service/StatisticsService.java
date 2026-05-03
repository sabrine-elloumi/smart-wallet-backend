package com.excellia.wallet.service;

import com.excellia.wallet.dto.DashboardDto;
import com.excellia.wallet.dto.StatisticsDto;
import com.excellia.wallet.dto.TransactionDto;
import com.excellia.wallet.entity.Category;
import com.excellia.wallet.entity.Transaction;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final TransactionRepository transactionRepository;
    private final CategoryService categoryService;

    public StatisticsDto getMonthlyStats(User user, String month) {
        YearMonth ym = month != null ? YearMonth.parse(month) : YearMonth.now();
        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime end = ym.atEndOfMonth().atTime(23, 59, 59);

        return buildStats(user, ym.toString(), start, end);
    }

    public StatisticsDto getYearlyStats(User user) {
        YearMonth now = YearMonth.now();
        LocalDateTime start = now.minusMonths(11).atDay(1).atStartOfDay();
        LocalDateTime end = now.atEndOfMonth().atTime(23, 59, 59);

        return buildStats(user, "12-months", start, end);
    }

    private StatisticsDto buildStats(User user, String period, LocalDateTime start, LocalDateTime end) {
        BigDecimal expenses = transactionRepository.sumTotalExpensesByPeriod(user.getId(), start, end);
        BigDecimal income = transactionRepository.sumTotalIncomeByPeriod(user.getId(), start, end);
        expenses = expenses != null ? expenses : BigDecimal.ZERO;
        income = income != null ? income : BigDecimal.ZERO;

        Map<UUID, Category> categories = categoryService.getAllAsMap();

        List<Transaction> all = transactionRepository
                .findByUserIdOrderByTransactionDateDesc(user.getId(), org.springframework.data.domain.Pageable.unpaged())
                .getContent().stream()
                .filter(t -> !t.getTransactionDate().isBefore(start) && !t.getTransactionDate().isAfter(end))
                .collect(Collectors.toList());

        Map<UUID, BigDecimal> byCategoryMap = all.stream()
                .filter(t -> "EXPENSE".equals(t.getType()))
                .collect(Collectors.groupingBy(
                        Transaction::getCategoryId,
                        Collectors.mapping(Transaction::getAmount,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add))));

        final BigDecimal totalExp = expenses;
        List<DashboardDto.CategoryBreakdown> breakdown = byCategoryMap.entrySet().stream()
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
                .sorted(Comparator.comparing(DashboardDto.CategoryBreakdown::getAmount).reversed())
                .collect(Collectors.toList());

        List<TransactionDto> topExpenses = all.stream()
                .filter(t -> "EXPENSE".equals(t.getType()))
                .sorted(Comparator.comparing(Transaction::getAmount).reversed())
                .limit(5)
                .map(t -> TransactionDto.fromEntity(t, categories.get(t.getCategoryId())))
                .collect(Collectors.toList());

        BigDecimal avg = all.isEmpty() ? BigDecimal.ZERO
                : expenses.add(income).divide(BigDecimal.valueOf(all.size()), 3, RoundingMode.HALF_UP);

        return StatisticsDto.builder()
                .period(period)
                .totalIncome(income)
                .totalExpenses(expenses)
                .netSavings(income.subtract(expenses))
                .transactionsCount(all.size())
                .byCategory(breakdown)
                .topExpenses(topExpenses)
                .avgTransaction(avg)
                .build();
    }

    public List<DashboardDto.MonthlyEvolution> getEvolution(User user, int monthsBack) {
        List<DashboardDto.MonthlyEvolution> evolution = new ArrayList<>();
        YearMonth current = YearMonth.now();

        for (int i = monthsBack - 1; i >= 0; i--) {
            YearMonth ym = current.minusMonths(i);
            LocalDateTime start = ym.atDay(1).atStartOfDay();
            LocalDateTime end = ym.atEndOfMonth().atTime(23, 59, 59);

            BigDecimal exp = transactionRepository.sumTotalExpensesByPeriod(user.getId(), start, end);
            BigDecimal inc = transactionRepository.sumTotalIncomeByPeriod(user.getId(), start, end);

            evolution.add(DashboardDto.MonthlyEvolution.builder()
                    .month(ym.toString())
                    .expenses(exp != null ? exp : BigDecimal.ZERO)
                    .income(inc != null ? inc : BigDecimal.ZERO)
                    .build());
        }

        return evolution;
    }
}
