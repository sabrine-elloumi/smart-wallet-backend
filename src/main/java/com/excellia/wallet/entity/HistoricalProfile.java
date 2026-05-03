package com.excellia.wallet.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "historical_profiles")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HistoricalProfile {

    @Id
    @Column(name = "client_id", length = 100)
    private String clientId;

    @Column(name = "profil", length = 50)
    private String profil;

    @Column(name = "montant_total")
    private Double montantTotal;

    @Column(name = "nb_transactions")
    private Integer nbTransactions;

    @Column(name = "montant_moyen")
    private Double montantMoyen;

    @Column(name = "imported_at")
    private LocalDateTime importedAt;
}