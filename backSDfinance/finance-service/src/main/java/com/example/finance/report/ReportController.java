package com.example.finance.report;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Rapports financiers mensuels : réservés aux leaders. */
@RestController
@RequestMapping("/api/finance/reports")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('LEADER')")
public class ReportController {

    private final MonthlyReportService reportService;

    @GetMapping
    public List<MonthlyReportSummary> list() {
        return reportService.list();
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        MonthlyReport report = reportService.get(id);
        String fileName = MonthlyReportMailer.fileName(YearMonth.parse(report.getPeriode()));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
                .body(report.getPdf());
    }

    /**
     * Génère (ou régénère) puis envoie le rapport d'un mois. Sans paramètre : le mois écoulé.
     * Sert à renvoyer un rapport dont l'envoi a échoué, ou à obtenir un point d'étape sur le mois en cours.
     */
    @PostMapping
    public MonthlyReportSummary generate(@RequestParam(required = false) String periode) {
        YearMonth month;
        try {
            month = periode == null || periode.isBlank() ? reportService.previousMonth() : YearMonth.parse(periode);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Période invalide : « " + periode + " » (format attendu AAAA-MM).");
        }
        return reportService.generateAndSend(month);
    }
}
