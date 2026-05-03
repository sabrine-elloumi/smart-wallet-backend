package com.excellia.wallet.service;

import com.excellia.wallet.dto.AlertDto;
import com.excellia.wallet.entity.Alert;
import com.excellia.wallet.entity.User;
import com.excellia.wallet.repository.AlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRepository alertRepository;
    private final NotificationService notificationService;

    public Alert createAnomalyAlert(UUID userId, UUID transactionId, String reason, String severity, double score) {
        Alert alert = Alert.builder()
                .userId(userId)
                .transactionId(transactionId)
                .type("ANOMALY")
                .severity(severity)
                .message(reason)
                .aiScore(BigDecimal.valueOf(score))
                .acknowledged(false)
                .build();
        Alert saved = alertRepository.save(alert);

        notificationService.sendNotification(
                userId,
                "ALERT",
                "Dépense inhabituelle détectée",
                reason
        );

        return saved;
    }

    public Alert createBudgetAlert(UUID userId, String message, String severity) {
        Alert alert = Alert.builder()
                .userId(userId)
                .type("BUDGET_LIMIT")
                .severity(severity)
                .message(message)
                .acknowledged(false)
                .build();
        Alert saved = alertRepository.save(alert);

        notificationService.sendNotification(userId, "BUDGET", "Alerte budget", message);
        return saved;
    }

    public List<AlertDto> getRecentAlerts(User user, int limit) {
        return alertRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .limit(limit)
                .map(AlertDto::fromEntity)
                .collect(Collectors.toList());
    }
}
