package com.excellia.wallet.controller;

import com.excellia.wallet.dto.BudgetDto;
import com.excellia.wallet.dto.BudgetRequest;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.service.BudgetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/budgets")
@Tag(name = "Budgets", description = "Gestion des budgets mensuels")
@RequiredArgsConstructor
public class BudgetController {

    private final BudgetService budgetService;

    @GetMapping
    @Operation(summary = "Liste des budgets pour un mois")
    public ResponseEntity<List<BudgetDto>> getBudgets(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String month) {
        return ResponseEntity.ok(budgetService.getUserBudgets(user, month));
    }

    @PostMapping
    @Operation(summary = "Créer un budget mensuel")
    public ResponseEntity<BudgetDto> createBudget(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody BudgetRequest request) {
        BudgetDto created = budgetService.createBudget(user, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un budget")
    public ResponseEntity<BudgetDto> updateBudget(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @Valid @RequestBody BudgetRequest request) {
        return ResponseEntity.ok(budgetService.updateBudget(user, UUID.fromString(id), request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un budget")
    public ResponseEntity<Void> deleteBudget(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        budgetService.deleteBudget(user, UUID.fromString(id));
        return ResponseEntity.noContent().build();
    }
}
