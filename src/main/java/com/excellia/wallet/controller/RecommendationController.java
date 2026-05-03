package com.excellia.wallet.controller;

import com.excellia.wallet.dto.RecommendationDto;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.service.RecommendationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/recommendations")
@Tag(name = "Recommendations", description = "Recommandations IA personnalisées")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping
    @Operation(summary = "Liste des recommandations actives")
    public ResponseEntity<List<RecommendationDto>> getRecommendations(
            @AuthenticationPrincipal User user,
            @RequestParam(defaultValue = "true") boolean activeOnly) {
        if (activeOnly) {
            return ResponseEntity.ok(recommendationService.getActiveRecommendations(user));
        }
        return ResponseEntity.ok(recommendationService.getAllRecommendations(user));
    }

    @PostMapping("/generate")
    @Operation(summary = "Générer des recommandations personnalisées à partir des données utilisateur")
    public ResponseEntity<List<RecommendationDto>> generate(
            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(recommendationService.generateRecommendations(user));
    }

    @PutMapping("/{id}/apply")
    @Operation(summary = "Marquer une recommandation comme appliquée")
    public ResponseEntity<RecommendationDto> apply(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        return ResponseEntity.ok(recommendationService.apply(user, UUID.fromString(id)));
    }

    @PutMapping("/{id}/dismiss")
    @Operation(summary = "Ignorer une recommandation")
    public ResponseEntity<RecommendationDto> dismiss(
            @AuthenticationPrincipal User user,
            @PathVariable String id) {
        return ResponseEntity.ok(recommendationService.dismiss(user, UUID.fromString(id)));
    }
}
