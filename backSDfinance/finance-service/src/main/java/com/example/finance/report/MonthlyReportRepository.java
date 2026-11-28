package com.example.finance.report;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MonthlyReportRepository extends JpaRepository<MonthlyReport, Long> {

    Optional<MonthlyReport> findByPeriode(String periode);

    boolean existsByPeriode(String periode);

    /** Liste sans charger les PDF (colonne LONGBLOB) */
    @Query("SELECT new com.example.finance.report.MonthlyReportSummary(r.id, r.periode, r.generatedAt, r.totalEntrees, "
            + "r.totalSorties, r.nombreOperations, r.statutEnvoi, r.destinataires, r.erreur) "
            + "FROM MonthlyReport r ORDER BY r.periode DESC")
    List<MonthlyReportSummary> findAllSummaries();
}
