package com.excellia.wallet.controller;

import com.excellia.wallet.dto.CategoryRequest;
import com.excellia.wallet.dto.UserDto;
import com.excellia.wallet.entity.AuditLog;
import com.excellia.wallet.entity.Category;
import com.excellia.wallet.service.AdminService;
import com.excellia.wallet.service.AuditService;
import com.excellia.wallet.service.CategoryService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin", description = "Endpoints administrateur (rôle ADMIN requis)")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final AuditService auditService;
    private final CategoryService categoryService;

    @GetMapping("/users")
    @Operation(summary = "Liste paginée des utilisateurs")
    public ResponseEntity<Page<UserDto>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.getAllUsers(PageRequest.of(page, size)));
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Détail d'un utilisateur")
    public ResponseEntity<UserDto> getUserById(@PathVariable String id) {
        return ResponseEntity.ok(adminService.getUserById(UUID.fromString(id)));
    }

    @GetMapping("/users/{id}/stats")
    @Operation(summary = "Statistiques détaillées d'un utilisateur")
    public ResponseEntity<Map<String, Object>> getUserStats(@PathVariable String id) {
        return ResponseEntity.ok(adminService.getUserStats(UUID.fromString(id)));
    }

    @PutMapping("/users/{id}/block")
    @Operation(summary = "Bloquer un utilisateur")
    public ResponseEntity<UserDto> blockUser(@PathVariable String id) {
        return ResponseEntity.ok(adminService.blockUser(UUID.fromString(id)));
    }

    @PutMapping("/users/{id}/unblock")
    @Operation(summary = "Débloquer un utilisateur")
    public ResponseEntity<UserDto> unblockUser(@PathVariable String id) {
        return ResponseEntity.ok(adminService.unblockUser(UUID.fromString(id)));
    }

    @DeleteMapping("/users/{id}")
    @Operation(summary = "Supprimer un utilisateur")
    public ResponseEntity<Void> deleteUser(@PathVariable String id) {
        adminService.deleteUser(UUID.fromString(id));
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/statistics")
    @Operation(summary = "Statistiques globales de la plateforme")
    public ResponseEntity<Map<String, Object>> getGlobalStats() {
        return ResponseEntity.ok(adminService.getGlobalStatistics());
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Dashboard admin")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        return ResponseEntity.ok(adminService.getGlobalStatistics());
    }

    @GetMapping("/ai/metrics")
    @Operation(summary = "Métriques du modèle IA")
    public ResponseEntity<Map<String, Object>> getAiMetrics() {
        return ResponseEntity.ok(adminService.getAiMetrics());
    }

    @PostMapping("/ai/retrain")
    @Operation(summary = "Déclencher un réentraînement du modèle avec active learning")
    public ResponseEntity<Map<String, Object>> retrainAi() {
        return ResponseEntity.ok(adminService.retrainAiModel());
    }

    @GetMapping("/ai/confusion-matrix")
    @Operation(summary = "Matrice de confusion du modèle IA")
    public ResponseEntity<Map<String, Object>> getConfusionMatrix() {
        return ResponseEntity.ok(adminService.getConfusionMatrix());
    }

    @GetMapping("/ai/history")
    @Operation(summary = "Historique des versions du modèle IA")
    public ResponseEntity<Map<String, Object>> getAiHistory() {
        return ResponseEntity.ok(adminService.getAiHistory());
    }

    @GetMapping("/top-users")
    @Operation(summary = "Top utilisateurs par nombre de transactions")
    public ResponseEntity<List<Map<String, Object>>> getTopUsers(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(adminService.getTopUsers(limit));
    }

    @GetMapping("/alerts")
    @Operation(summary = "Alertes système")
    public ResponseEntity<List<Map<String, Object>>> getAlerts() {
        return ResponseEntity.ok(adminService.getSystemAlerts());
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "Logs d'audit paginés")
    public ResponseEntity<Page<AuditLog>> getAuditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(auditService.getAllLogs(PageRequest.of(page, size)));
    }

    @GetMapping("/categories")
    @Operation(summary = "Liste des catégories système")
    public ResponseEntity<List<Category>> getSystemCategories() {
        return ResponseEntity.ok(
                categoryService.getAllAvailableForUser(UUID.randomUUID())
                        .stream()
                        .filter(c -> Boolean.TRUE.equals(c.getIsSystem()))
                        .toList());
    }

    @PostMapping("/categories")
    @Operation(summary = "Créer une catégorie système")
    public ResponseEntity<Category> createSystemCategory(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.ok(categoryService.createSystemCategory(request));
    }

    @PutMapping("/categories/{id}")
    @Operation(summary = "Modifier une catégorie système")
    public ResponseEntity<Category> updateSystemCategory(
            @PathVariable String id,
            @Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.ok(categoryService.updateSystemCategory(UUID.fromString(id), request));
    }

    @DeleteMapping("/categories/{id}")
    @Operation(summary = "Supprimer une catégorie système")
    public ResponseEntity<Void> deleteSystemCategory(@PathVariable String id) {
        categoryService.deleteSystemCategory(UUID.fromString(id));
        return ResponseEntity.noContent().build();
    }
}
