package com.example.finance.report;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Rapport financier mensuel déjà généré.
 *
 * On conserve le PDF en base : les leaders peuvent le retélécharger depuis l'application,
 * et la contrainte d'unicité sur la période garantit qu'un mois n'est envoyé qu'une fois,
 * même si le service redémarre.
 */
@Entity
@Table(name = "monthly_reports")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyReport {

    public enum StatutEnvoi {
        /** E-mail envoyé à au moins un leader */
        ENVOYE,
        /** Aucun leader n'a d'adresse e-mail : rapport disponible uniquement dans l'application */
        AUCUN_DESTINATAIRE,
        /** L'envoi a échoué (serveur SMTP injoignable…) : le rapport reste téléchargeable */
        ECHEC_ENVOI
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Mois couvert, au format AAAA-MM */
    @Column(name = "periode", nullable = false, unique = true, length = 7)
    private String periode;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;

    @Column(name = "total_entrees", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalEntrees;

    @Column(name = "total_sorties", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalSorties;

    @Column(name = "nombre_operations", nullable = false)
    private int nombreOperations;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_envoi", nullable = false, columnDefinition = "VARCHAR(30)")
    private StatutEnvoi statutEnvoi;

    /** Adresses e-mail des destinataires, séparées par des virgules */
    @Column(name = "destinataires", columnDefinition = "TEXT")
    private String destinataires;

    @Column(name = "erreur", length = 1000)
    private String erreur;

    @Basic(fetch = FetchType.LAZY)
    @Column(name = "pdf", nullable = false, columnDefinition = "LONGBLOB")
    private byte[] pdf;
}
