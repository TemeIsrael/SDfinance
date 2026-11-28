package com.example.finance.report;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Métadonnées d'un rapport mensuel (sans le PDF), pour l'affichage de la liste. */
public record MonthlyReportSummary(
        Long id,
        String periode,
        LocalDateTime generatedAt,
        BigDecimal totalEntrees,
        BigDecimal totalSorties,
        int nombreOperations,
        MonthlyReport.StatutEnvoi statutEnvoi,
        String destinataires,
        String erreur) {
}
