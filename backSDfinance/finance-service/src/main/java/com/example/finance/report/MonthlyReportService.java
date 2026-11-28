package com.example.finance.report;

import com.example.common.exception.NotFoundException;
import com.example.finance.client.InternalServicesClient;
import com.example.finance.client.InternalServicesClient.GroupCount;
import com.example.finance.client.InternalServicesClient.LeaderContact;
import com.example.finance.model.FinanceRecord;
import com.example.finance.repository.FinanceRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.List;

/**
 * Génère, archive et envoie le rapport financier mensuel.
 *
 * Étapes : calcul des chiffres du mois → mise en page PDF → envoi aux leaders → archivage en base.
 * Un échec d'envoi n'empêche pas l'archivage : le rapport reste téléchargeable dans l'application
 * et peut être renvoyé depuis la page « Rapports ».
 */
@Service
public class MonthlyReportService {

    private static final Logger log = LoggerFactory.getLogger(MonthlyReportService.class);

    private final FinanceRecordRepository recordRepository;
    private final MonthlyReportRepository reportRepository;
    private final MonthlyReportPdfGenerator pdfGenerator;
    private final MonthlyReportMailer mailer;
    private final InternalServicesClient internalClient;
    private final ZoneId zone;
    private final Clock clock;

    public MonthlyReportService(FinanceRecordRepository recordRepository,
                                MonthlyReportRepository reportRepository,
                                MonthlyReportPdfGenerator pdfGenerator,
                                MonthlyReportMailer mailer,
                                InternalServicesClient internalClient,
                                @Value("${report.zone:Europe/Paris}") String zone,
                                Clock clock) {
        this.recordRepository = recordRepository;
        this.reportRepository = reportRepository;
        this.pdfGenerator = pdfGenerator;
        this.mailer = mailer;
        this.internalClient = internalClient;
        this.zone = ZoneId.of(zone);
        this.clock = clock;
    }

    /** Mois qui vient de se terminer, dans le fuseau horaire de l'église. */
    public YearMonth previousMonth() {
        return YearMonth.now(clock.withZone(zone)).minusMonths(1);
    }

    /** Utilisé par la tâche planifiée : ne fait rien si le rapport du mois existe déjà. */
    public void generateIfMissing(YearMonth periode) {
        if (reportRepository.existsByPeriode(periode.toString())) {
            log.info("Rapport {} déjà généré : rien à faire.", periode);
            return;
        }
        generateAndSend(periode);
    }

    /**
     * Génère (ou régénère) le rapport de la période et l'envoie aux leaders.
     * Le mois en cours est accepté (données partielles, arrêtées à aujourd'hui) ; un mois futur, non.
     */
    @Transactional
    public MonthlyReportSummary generateAndSend(YearMonth periode) {
        LocalDate today = LocalDate.now(clock.withZone(zone));
        YearMonth current = YearMonth.from(today);
        if (periode.isAfter(current)) {
            throw new IllegalArgumentException("Impossible de générer le rapport d'un mois futur (" + periode + ").");
        }
        LocalDate arreteAu = periode.equals(current) ? today : periode.atEndOfMonth();

        List<FinanceRecord> records = recordRepository.findByDateOperationBetween(periode.atDay(1), periode.atEndOfMonth());
        MonthlyReportData data = MonthlyReportData.build(periode, arreteAu, records, fetchEffectifs());
        LocalDateTime generatedAt = LocalDateTime.now(clock.withZone(zone));
        byte[] pdf = pdfGenerator.generate(data, generatedAt);

        MonthlyReport report = reportRepository.findByPeriode(periode.toString()).orElseGet(MonthlyReport::new);
        report.setPeriode(periode.toString());
        report.setGeneratedAt(generatedAt);
        report.setTotalEntrees(data.totalEntrees());
        report.setTotalSorties(data.totalSorties());
        report.setNombreOperations(data.nombreOperations());
        report.setPdf(pdf);
        deliver(report, periode, data, pdf);

        MonthlyReport saved = reportRepository.save(report);
        log.info("Rapport {} : {} opération(s), statut d'envoi {}.", periode, data.nombreOperations(), saved.getStatutEnvoi());
        return toSummary(saved);
    }

    public List<MonthlyReportSummary> list() {
        return reportRepository.findAllSummaries();
    }

    @Transactional(readOnly = true)
    public MonthlyReport get(Long id) {
        return reportRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Rapport introuvable : " + id));
    }

    // ------------------------------------------------------------------

    private void deliver(MonthlyReport report, YearMonth periode, MonthlyReportData data, byte[] pdf) {
        report.setErreur(null);
        List<String> recipients;
        try {
            recipients = internalClient.leaders().stream()
                    .map(LeaderContact::email)
                    .filter(e -> e != null && !e.isBlank())
                    .distinct()
                    .toList();
        } catch (RuntimeException e) {
            log.warn("Liste des leaders indisponible pour le rapport {} : {}", periode, e.getMessage());
            report.setStatutEnvoi(MonthlyReport.StatutEnvoi.ECHEC_ENVOI);
            report.setDestinataires(null);
            report.setErreur(truncate("Liste des leaders indisponible (auth-service) : " + e.getMessage()));
            return;
        }

        report.setDestinataires(String.join(", ", recipients));
        if (recipients.isEmpty()) {
            log.warn("Rapport {} : aucun leader n'a d'adresse e-mail, le rapport n'est disponible que dans l'application.", periode);
            report.setStatutEnvoi(MonthlyReport.StatutEnvoi.AUCUN_DESTINATAIRE);
            return;
        }
        try {
            mailer.send(periode, data, pdf, recipients);
            report.setStatutEnvoi(MonthlyReport.StatutEnvoi.ENVOYE);
        } catch (RuntimeException e) {
            log.error("Échec de l'envoi du rapport {} : {}", periode, e.getMessage());
            report.setStatutEnvoi(MonthlyReport.StatutEnvoi.ECHEC_ENVOI);
            report.setErreur(truncate("Envoi de l'e-mail impossible : " + e.getMessage()));
        }
    }

    /** Effectifs par groupe ; {@code null} si le member-service ne répond pas (le rapport est tout de même produit). */
    private List<GroupCount> fetchEffectifs() {
        try {
            return internalClient.membersSummary();
        } catch (RuntimeException e) {
            log.warn("Effectifs indisponibles pour le rapport : {}", e.getMessage());
            return null;
        }
    }

    private static String truncate(String s) {
        return s.length() <= 1000 ? s : s.substring(0, 997) + "...";
    }

    static MonthlyReportSummary toSummary(MonthlyReport r) {
        return new MonthlyReportSummary(r.getId(), r.getPeriode(), r.getGeneratedAt(), r.getTotalEntrees(),
                r.getTotalSorties(), r.getNombreOperations(), r.getStatutEnvoi(), r.getDestinataires(), r.getErreur());
    }
}
