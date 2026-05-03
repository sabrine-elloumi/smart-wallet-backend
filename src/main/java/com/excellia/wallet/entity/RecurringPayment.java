package com.excellia.wallet.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "recurring_payments")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecurringPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 255)
    private String merchant;

    @Column(name = "average_amount", nullable = false, precision = 15, scale = 3)
    private BigDecimal averageAmount;

    @Column(name = "frequency_days", nullable = false)
    private Integer frequencyDays;

    @Column(name = "next_expected_date")
    private LocalDate nextExpectedDate;

    @Column(name = "category_id")
    private UUID categoryId;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Column(name = "detected_at", nullable = false, updatable = false)
    private LocalDateTime detectedAt;

    @PrePersist
    protected void onCreate() {
        detectedAt = LocalDateTime.now();
    }
}
