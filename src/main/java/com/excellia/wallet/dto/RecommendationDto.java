package com.excellia.wallet.dto;

import com.excellia.wallet.entity.Recommendation;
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
public class RecommendationDto {
    private String id;
    private String type;
    private String title;
    private String message;
    private BigDecimal potentialSavings;
    private String priority;
    private String status;
    private LocalDateTime createdAt;

    public static RecommendationDto fromEntity(Recommendation r) {
        return RecommendationDto.builder()
                .id(r.getId().toString())
                .type(r.getType())
                .title(r.getTitle())
                .message(r.getMessage())
                .potentialSavings(r.getPotentialSavings())
                .priority(r.getPriority())
                .status(r.getStatus())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
