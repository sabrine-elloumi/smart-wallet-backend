package com.excellia.wallet.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TransactionRequest {

    @NotNull(message = "Le montant est obligatoire")
    @Positive(message = "Le montant doit être strictement positif")
    private BigDecimal amount;

    @NotBlank(message = "La description est obligatoire")
    @Size(max = 255, message = "La description ne doit pas dépasser 255 caractères")
    private String description;

    @NotBlank(message = "Le type est obligatoire (EXPENSE ou INCOME)")
    @Pattern(regexp = "^(EXPENSE|INCOME)$", message = "Le type doit être EXPENSE ou INCOME")
    private String type;

    private LocalDateTime transactionDate;

    private String categoryId;
}
