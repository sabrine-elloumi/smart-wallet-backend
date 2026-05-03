package com.excellia.wallet.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "profile_recommendations")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfileRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "profil", unique = true, nullable = false, length = 50)
    private String profil;

    @Column(name = "recommendation_1", columnDefinition = "TEXT")
    private String recommendation1;

    @Column(name = "recommendation_2", columnDefinition = "TEXT")
    private String recommendation2;

    @Column(name = "recommendation_3", columnDefinition = "TEXT")
    private String recommendation3;

    @Column(name = "recommendation_alert", columnDefinition = "TEXT")
    private String recommendationAlert;
}
