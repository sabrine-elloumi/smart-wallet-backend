package com.excellia.wallet.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsDto {
    private String period;
    private BigDecimal totalIncome;
    private BigDecimal totalExpenses;
    private BigDecimal netSavings;
    private Integer transactionsCount;
    private List<DashboardDto.CategoryBreakdown> byCategory;
    private List<TransactionDto> topExpenses;
    private BigDecimal avgTransaction;
}
