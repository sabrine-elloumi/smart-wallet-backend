package com.excellia.wallet.controller;

import com.excellia.wallet.dto.TransactionDto;
import com.excellia.wallet.dto.TransactionRequest;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/transactions")
@Tag(name = "Transactions", description = "Gestion des transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @GetMapping
    @Operation(summary = "Liste des transactions paginées")
    public ResponseEntity<Page<TransactionDto>> getTransactions(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(transactionService.getUserTransactions(user, pageable));
    }

    @PostMapping
    @Operation(summary = "Ajouter une transaction (catégorisation IA automatique)")
    public ResponseEntity<TransactionDto> addTransaction(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody TransactionRequest request) {
        TransactionDto created = transactionService.addTransaction(user, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'une transaction")
    public ResponseEntity<TransactionDto> getTransaction(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        return ResponseEntity.ok(transactionService.getTransaction(user, UUID.fromString(id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une transaction")
    public ResponseEntity<TransactionDto> updateTransaction(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @Valid @RequestBody TransactionRequest request) {
        return ResponseEntity.ok(transactionService.updateTransaction(user, UUID.fromString(id), request));
    }

    @PutMapping("/{id}/category")
    @Operation(summary = "Corriger la catégorie (feedback IA)")
    public ResponseEntity<TransactionDto> correctCategory(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        String newCategoryId = body.get("categoryId");
        return ResponseEntity.ok(transactionService.correctCategory(user, UUID.fromString(id), newCategoryId));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une transaction")
    public ResponseEntity<Void> deleteTransaction(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        transactionService.deleteTransaction(user, UUID.fromString(id));
        return ResponseEntity.noContent().build();
    }
}
