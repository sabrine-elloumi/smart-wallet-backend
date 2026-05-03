package com.excellia.wallet.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "profile_offers")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfileOffer {

    @Id
    @Column(name = "profil", length = 50)
    private String profil;

    @Column(name = "cashback_rate", precision = 5, scale = 2)
    private BigDecimal cashbackRate;

    @Column(name = "offer_description", columnDefinition = "TEXT")
    private String offerDescription;
}