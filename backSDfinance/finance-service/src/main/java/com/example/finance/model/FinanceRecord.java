package com.example.finance.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "finance_records", indexes = {
        @Index(name = "idx_finance_groupe", columnList = "groupe_id"),
        @Index(name = "idx_finance_caisse", columnList = "caisse_id"),
        @Index(name = "idx_finance_membre", columnList = "membre_id"),
        @Index(name = "idx_finance_date", columnList = "date_operation")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinanceRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public enum RecordType {
        /** Dépôt / retrait sur une caisse (description = "depot" ou "retrait"), utilisé par le frontend */
        TRANSACTION_CAISSE,
        PAIEMENT_MEMBRE, ENTREE_CAISSE, SORTIE_CAISSE
    }

    // VARCHAR plutôt qu'un ENUM MySQL : ajouter une valeur à l'enum Java ne casse pas la base
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(30)")
    private RecordType typeRecord;

    @Column(name = "caisse_id", nullable = false)
    private String caisseId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal montant;

    @Column(name = "date_operation", nullable = false)
    private LocalDate dateOperation;

    @Column(length = 512)
    private String description;

    /** Motif d'une transaction de caisse (ex. FACTURES, TRANSPORT_DES_MEMBRES, DIMES) */
    @Column(name = "motif", length = 100)
    private String motif;

    /**
     * Nom du membre tel que saisi : conservé pour pouvoir retrouver un paiement à partir d'un nom
     * (y compris pour une personne qui n'a pas de fiche membre).
     */
    @Column(name = "membre_nom")
    private String membreNom;

    /**
     * Identifiant de la fiche membre (member-service) : lien fiable utilisé pour qu'un MEMBRE
     * retrouve ses propres paiements, insensible aux homonymes et aux fautes de frappe.
     */
    @Column(name = "membre_id")
    private Long membreId;

    @Column(name = "membre_groupe_id")
    private Long membreGroupeId;

    @Column(name = "groupe_id")
    private Long groupeId;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
