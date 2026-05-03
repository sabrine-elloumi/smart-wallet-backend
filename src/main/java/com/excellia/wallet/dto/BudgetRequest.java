package com.excellia.wallet.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BudgetRequest {

    @NotBlank(message = "L'ID de la catégorie est obligatoire")
    private String categoryId;

    @NotNull(message = "Le montant est obligatoire")
    @Positive(message = "Le montant doit être strictement positif")
    private BigDecimal amount;

    @Pattern(regexp = "^\\d{4}-\\d{2}$", message = "Le mois doit être au format YYYY-MM")
    private String month;
}
