package com.excellia.wallet.controller;

import com.excellia.wallet.dto.StatisticsDto;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.service.StatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/statistics")
@Tag(name = "Statistics", description = "Statistiques et agrégations")
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/monthly")
    @Operation(summary = "Statistiques mensuelles")
    public ResponseEntity<StatisticsDto> getMonthlyStats(
            @AuthenticationPrincipal User user,
            @RequestParam(required = false) String month) {
        return ResponseEntity.ok(statisticsService.getMonthlyStats(user, month));
    }

    @GetMapping("/yearly")
    @Operation(summary = "Statistiques sur 12 mois")
    public ResponseEntity<StatisticsDto> getYearlyStats(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(statisticsService.getYearlyStats(user));
    }
}
