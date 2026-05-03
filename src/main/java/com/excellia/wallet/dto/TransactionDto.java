package com.excellia.wallet.dto;

import com.excellia.wallet.entity.Category;
import com.excellia.wallet.entity.Transaction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionDto {

    private String id;
    private BigDecimal amount;
    private String description;
    private String type;
    private LocalDateTime transactionDate;
    private CategoryDto category;
    private BigDecimal aiConfidence;
    private Boolean isAnomaly;
    private Boolean isRecurring;
    private LocalDateTime createdAt;

    public static TransactionDto fromEntity(Transaction transaction, Category category) {
        return TransactionDto.builder()
                .id(transaction.getId().toString())
                .amount(transaction.getAmount())
                .description(transaction.getDescription())
                .type(transaction.getType())
                .transactionDate(transaction.getTransactionDate())
                .category(category != null ? CategoryDto.fromEntity(category) : null)
                .aiConfidence(transaction.getAiConfidence())
                .isAnomaly(transaction.getIsAnomaly())
                .isRecurring(transaction.getIsRecurring())
                .createdAt(transaction.getCreatedAt())
                .build();
    }
}
