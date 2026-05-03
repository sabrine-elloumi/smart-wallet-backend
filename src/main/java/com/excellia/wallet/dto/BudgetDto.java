package com.excellia.wallet.dto;

import com.excellia.wallet.entity.Budget;
import com.excellia.wallet.entity.Category;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BudgetDto {

    private String id;
    private CategoryDto category;
    private BigDecimal amount;
    private BigDecimal spent;
    private BigDecimal remaining;
    private Double percentage;
    private String period;
    private String month;
    private String status;

    public static BudgetDto fromEntity(Budget budget, Category category) {
        BigDecimal remaining = budget.getAmount().subtract(budget.getSpent());

        double percentage = 0.0;
        if (budget.getAmount().compareTo(BigDecimal.ZERO) > 0) {
            percentage = budget.getSpent()
                    .multiply(BigDecimal.valueOf(100))
                    .divide(budget.getAmount(), 2, RoundingMode.HALF_UP)
                    .doubleValue();
        }

        String status;
        if (percentage >= 100) {
            status = "EXCEEDED";
        } else if (percentage >= 90) {
            status = "CRITICAL";
        } else if (percentage >= 70) {
            status = "WARNING";
        } else {
            status = "OK";
        }

        return BudgetDto.builder()
                .id(budget.getId().toString())
                .category(category != null ? CategoryDto.fromEntity(category) : null)
                .amount(budget.getAmount())
                .spent(budget.getSpent())
                .remaining(remaining)
                .percentage(percentage)
                .period(budget.getPeriod())
                .month(budget.getMonth())
                .status(status)
                .build();
    }
}
