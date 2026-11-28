package com.example.finance.report;

import com.example.finance.client.InternalServicesClient.GroupCount;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MonthlyReportPdfGeneratorTest {

    private final MonthlyReportPdfGenerator generator = new MonthlyReportPdfGenerator();

    @Test
    void produitUnPdfLisibleAvecLesChiffresDuMois() throws Exception {
        MonthlyReportData data = MonthlyReportData.build(MonthlyReportDataTest.OCTOBRE,
                MonthlyReportDataTest.OCTOBRE.atEndOfMonth(), MonthlyReportDataTest.operationsDOctobre(),
                List.of(new GroupCount(1L, 12L), new GroupCount(2L, 8L)));

        byte[] pdf = generator.generate(data, LocalDateTime.of(2026, 11, 1, 0, 5));

        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        PdfReader reader = new PdfReader(pdf);
        String page1 = new PdfTextExtractor(reader).getTextFromPage(1);
        assertThat(page1)
                .contains("Rapport financier mensuel")
                .contains("Octobre 2026")
                .contains("118 500 FCFA")   // entrées
                .contains("34 000 FCFA")    // sorties
                .contains("Jean Dupont");
        reader.close();
    }

    @Test
    void produitUnPdfMemeSansOperationNiEffectifs() {
        MonthlyReportData data = MonthlyReportData.build(MonthlyReportDataTest.OCTOBRE,
                MonthlyReportDataTest.OCTOBRE.atEndOfMonth(), List.of(), null);
        assertThat(generator.generate(data, LocalDateTime.now())).isNotEmpty();
    }

    @Test
    void formateLesMontantsEnFcfa() {
        assertThat(MonthlyReportPdfGenerator.fcfa(new BigDecimal("1250000"))).isEqualTo("1 250 000 FCFA");
        assertThat(MonthlyReportPdfGenerator.fcfa(null)).isEqualTo("0 FCFA");
        assertThat(MonthlyReportPdfGenerator.moisLabel(java.time.YearMonth.of(2026, 2))).isEqualTo("Février 2026");
        assertThat(MonthlyReportPdfGenerator.deMois(java.time.YearMonth.of(2026, 10))).isEqualTo("d'octobre 2026");
        assertThat(MonthlyReportPdfGenerator.deMois(java.time.YearMonth.of(2026, 8))).isEqualTo("d'août 2026");
        assertThat(MonthlyReportPdfGenerator.deMois(java.time.YearMonth.of(2026, 11))).isEqualTo("de novembre 2026");
    }
}
