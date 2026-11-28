package com.example.finance.report;

import com.example.finance.client.InternalServicesClient;
import com.example.finance.client.InternalServicesClient.LeaderContact;
import com.example.finance.repository.FinanceRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MonthlyReportServiceTest {

    /** 1er novembre 2026, 00h05 à Paris */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-10-31T23:05:00Z"), ZoneOffset.UTC);

    private FinanceRecordRepository records;
    private MonthlyReportRepository reports;
    private MonthlyReportMailer mailer;
    private InternalServicesClient client;
    private MonthlyReportService service;

    @BeforeEach
    void setUp() {
        records = mock(FinanceRecordRepository.class);
        reports = mock(MonthlyReportRepository.class);
        mailer = mock(MonthlyReportMailer.class);
        client = mock(InternalServicesClient.class);
        service = new MonthlyReportService(records, reports, new MonthlyReportPdfGenerator(), mailer, client,
                "Europe/Paris", CLOCK);

        when(records.findByDateOperationBetween(any(), any())).thenReturn(MonthlyReportDataTest.operationsDOctobre());
        when(reports.findByPeriode(anyString())).thenReturn(Optional.empty());
        when(reports.save(any(MonthlyReport.class))).thenAnswer(inv -> inv.getArgument(0));
        when(client.membersSummary()).thenReturn(List.of());
    }

    @Test
    void leMoisPrecedentSeCalculeDansLeFuseauDeLEglise() {
        // À 23h05 UTC le 31 octobre, il est déjà le 1er novembre à Paris : le mois écoulé est octobre
        assertThat(service.previousMonth()).isEqualTo(YearMonth.of(2026, 10));
    }

    @Test
    void envoieLeRapportAuxLeadersQuiOntUneAdresse() {
        when(client.leaders()).thenReturn(List.of(
                new LeaderContact("Leader 1", "leader1@eglise.org"),
                new LeaderContact("Leader 2", null),
                new LeaderContact("Leader 3", "leader1@eglise.org")));

        MonthlyReportSummary summary = service.generateAndSend(YearMonth.of(2026, 10));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> to = ArgumentCaptor.forClass(List.class);
        verify(mailer).send(eq(YearMonth.of(2026, 10)), any(), any(byte[].class), to.capture());
        assertThat(to.getValue()).containsExactly("leader1@eglise.org");
        assertThat(summary.statutEnvoi()).isEqualTo(MonthlyReport.StatutEnvoi.ENVOYE);
        assertThat(summary.nombreOperations()).isEqualTo(7);
        assertThat(summary.totalEntrees()).isEqualByComparingTo("118500");
    }

    @Test
    void sansLeaderJoignableLeRapportEstQuandMemeArchive() {
        when(client.leaders()).thenReturn(List.of(new LeaderContact("Leader", " ")));

        MonthlyReportSummary summary = service.generateAndSend(YearMonth.of(2026, 10));

        verifyNoInteractions(mailer);
        assertThat(summary.statutEnvoi()).isEqualTo(MonthlyReport.StatutEnvoi.AUCUN_DESTINATAIRE);
        ArgumentCaptor<MonthlyReport> saved = ArgumentCaptor.forClass(MonthlyReport.class);
        verify(reports).save(saved.capture());
        assertThat(saved.getValue().getPdf()).isNotEmpty();
    }

    @Test
    void unEchecDEnvoiEstConsigneSansPerdreLeRapport() {
        when(client.leaders()).thenReturn(List.of(new LeaderContact("Leader", "leader@eglise.org")));
        doThrow(new RuntimeException("SMTP injoignable")).when(mailer).send(any(), any(), any(), any());

        MonthlyReportSummary summary = service.generateAndSend(YearMonth.of(2026, 10));

        assertThat(summary.statutEnvoi()).isEqualTo(MonthlyReport.StatutEnvoi.ECHEC_ENVOI);
        assertThat(summary.erreur()).contains("SMTP injoignable");
    }

    @Test
    void leRapportEstProduitMemeSiLeServiceDesMembresNeRepondPas() {
        when(client.membersSummary()).thenThrow(new RuntimeException("timeout"));
        when(client.leaders()).thenReturn(List.of());

        assertThat(service.generateAndSend(YearMonth.of(2026, 10)).statutEnvoi())
                .isEqualTo(MonthlyReport.StatutEnvoi.AUCUN_DESTINATAIRE);
    }

    @Test
    void neRegenerePasUnMoisDejaTraiteParLaTachePlanifiee() {
        when(reports.existsByPeriode("2026-10")).thenReturn(true);

        service.generateIfMissing(YearMonth.of(2026, 10));

        verifyNoInteractions(records, mailer);
        verify(reports, never()).save(any());
    }

    @Test
    void refuseUnMoisFutur() {
        assertThatThrownBy(() -> service.generateAndSend(YearMonth.of(2026, 12)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
