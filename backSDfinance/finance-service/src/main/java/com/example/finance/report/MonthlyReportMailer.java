package com.example.finance.report;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.List;

/** Envoie le rapport mensuel en pièce jointe aux leaders. */
@Component
public class MonthlyReportMailer {

    private final JavaMailSender mailSender;
    private final String from;
    private final String appUrl;

    public MonthlyReportMailer(JavaMailSender mailSender,
                               @Value("${report.mail-from}") String from,
                               @Value("${report.app-url:}") String appUrl) {
        this.mailSender = mailSender;
        this.from = from;
        this.appUrl = appUrl;
    }

    public void send(YearMonth periode, MonthlyReportData data, byte[] pdf, List<String> recipients) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            // Un seul e-mail, leaders en copie cachée : les adresses ne sont pas divulguées entre eux
            helper.setTo(from);
            helper.setBcc(recipients.toArray(String[]::new));
            helper.setSubject("SDfinance — Rapport financier " + MonthlyReportPdfGenerator.deMois(periode));
            helper.setText(body(periode, data), false);
            helper.addAttachment(fileName(periode), new ByteArrayResource(pdf), "application/pdf");
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new IllegalStateException("Impossible de construire l'e-mail du rapport : " + e.getMessage(), e);
        }
    }

    public static String fileName(YearMonth periode) {
        return "rapport-financier-" + periode + ".pdf";
    }

    private String body(YearMonth periode, MonthlyReportData data) {
        StringBuilder sb = new StringBuilder()
                .append("Bonjour,\n\n")
                .append("Vous trouverez en pièce jointe le rapport financier ").append(MonthlyReportPdfGenerator.deMois(periode)).append(".\n\n")
                .append("  • Entrées : ").append(MonthlyReportPdfGenerator.fcfa(data.totalEntrees())).append('\n')
                .append("  • Sorties : ").append(MonthlyReportPdfGenerator.fcfa(data.totalSorties())).append('\n')
                .append("  • Solde du mois : ").append(MonthlyReportPdfGenerator.fcfa(data.solde())).append('\n')
                .append("  • Opérations : ").append(data.nombreOperations()).append("\n\n");
        if (appUrl != null && !appUrl.isBlank()) {
            sb.append("Les rapports précédents restent consultables dans l'application : ")
                    .append(appUrl).append("/rapports\n\n");
        }
        return sb.append("Ce message est envoyé automatiquement par SDfinance à la fin de chaque mois.\n").toString();
    }
}
