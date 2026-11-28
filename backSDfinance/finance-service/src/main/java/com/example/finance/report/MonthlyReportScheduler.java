package com.example.finance.report;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Déclenche le rapport mensuel.
 *
 * - Chaque 1er du mois à 00h05 (heure de l'église) : rapport du mois qui vient de se terminer.
 * - Au démarrage du service : rattrapage si le rapport du mois précédent n'a pas été produit
 *   (serveur éteint au moment prévu, par exemple).
 */
@Component
public class MonthlyReportScheduler {

    private static final Logger log = LoggerFactory.getLogger(MonthlyReportScheduler.class);

    private final MonthlyReportService reportService;
    private final boolean catchUpOnStartup;

    public MonthlyReportScheduler(MonthlyReportService reportService,
                                  @Value("${report.catch-up-on-startup:true}") boolean catchUpOnStartup) {
        this.reportService = reportService;
        this.catchUpOnStartup = catchUpOnStartup;
    }

    @Scheduled(cron = "${report.cron:0 5 0 1 * *}", zone = "${report.zone:Europe/Paris}")
    public void generateMonthlyReport() {
        run("planifié");
    }

    @EventListener(ApplicationReadyEvent.class)
    public void catchUp() {
        if (catchUpOnStartup) {
            run("rattrapage au démarrage");
        }
    }

    private void run(String trigger) {
        try {
            reportService.generateIfMissing(reportService.previousMonth());
        } catch (RuntimeException e) {
            // Ne jamais faire tomber le service : on réessaiera au prochain démarrage ou via la page Rapports
            log.error("Rapport mensuel ({}) en échec : {}", trigger, e.getMessage(), e);
        }
    }
}
