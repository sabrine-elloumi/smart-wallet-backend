package com.excellia.wallet.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardDto {
    private BigDecimal balance;
    private BigDecimal income;
    private BigDecimal expenses;
    private BigDecimal comparedToLastMonthExpenses;
    private List<CategoryBreakdown> byCategory;
    private List<MonthlyEvolution> evolution;
    private Prediction prediction;
    private List<AlertDto> recentAlerts;
    private List<BudgetDto> activeBudgets;
    private List<RecommendationDto> topRecommendations;
    private List<TransactionDto> lastTransactions;
    private long unreadNotifications;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategoryBreakdown {
        private String category;
        private String icon;
        private String color;
        private BigDecimal amount;
        private Double percentage;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MonthlyEvolution {
        private String month;
        private BigDecimal expenses;
        private BigDecimal income;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Prediction {
        private BigDecimal nextMonthTotal;
        private String trend;
        private Double trendPercentage;
        private Double confidence;
    }
}
