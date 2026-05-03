package com.excellia.wallet.controller;

import com.excellia.wallet.dto.CategoryDto;
import com.excellia.wallet.dto.CategoryRequest;
import com.excellia.wallet.entity.Category;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.service.CategoryService;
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
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories", description = "Gestion des catégories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    @Operation(summary = "Liste de toutes les catégories disponibles pour l'utilisateur")
    public ResponseEntity<List<CategoryDto>> getCategories(@AuthenticationPrincipal User user) {
        List<CategoryDto> categories = categoryService.getAllAvailableForUser(user.getId()).stream()
                .map(CategoryDto::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(categories);
    }

    @GetMapping("/mine")
    @Operation(summary = "Liste des catégories personnalisées de l'utilisateur")
    public ResponseEntity<List<CategoryDto>> getMyCategories(@AuthenticationPrincipal User user) {
        List<CategoryDto> categories = categoryService.getUserCategories(user.getId()).stream()
                .map(CategoryDto::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(categories);
    }

    @PostMapping
    @Operation(summary = "Créer une catégorie personnalisée")
    public ResponseEntity<CategoryDto> createCategory(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody CategoryRequest request) {
        Category created = categoryService.createCategory(user, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(CategoryDto.fromEntity(created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une catégorie personnalisée")
    public ResponseEntity<CategoryDto> updateCategory(
            @AuthenticationPrincipal User user,
            @PathVariable String id,
            @Valid @RequestBody CategoryRequest request) {
        Category updated = categoryService.updateCategory(
                user, UUID.fromString(id), request);
        return ResponseEntity.ok(CategoryDto.fromEntity(updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une catégorie personnalisée (réaffecte transactions à 'Autre')")
    public ResponseEntity<Void> deleteCategory(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        categoryService.deleteCategory(user, UUID.fromString(id));
        return ResponseEntity.noContent().build();
    }
}
