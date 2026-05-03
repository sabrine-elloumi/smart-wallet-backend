package com.excellia.wallet.dto;

import com.excellia.wallet.entity.Alert;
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
public class AlertDto {
    private String id;
    private String transactionId;
    private String type;
    private String severity;
    private String message;
    private BigDecimal aiScore;
    private Boolean acknowledged;
    private LocalDateTime createdAt;

    public static AlertDto fromEntity(Alert a) {
        return AlertDto.builder()
                .id(a.getId().toString())
                .transactionId(a.getTransactionId() != null ? a.getTransactionId().toString() : null)
                .type(a.getType())
                .severity(a.getSeverity())
                .message(a.getMessage())
                .aiScore(a.getAiScore())
                .acknowledged(a.getAcknowledged())
                .createdAt(a.getCreatedAt())
                .build();
    }
}
