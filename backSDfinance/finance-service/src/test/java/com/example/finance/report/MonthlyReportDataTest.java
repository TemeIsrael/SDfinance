package com.example.finance.report;

import com.example.finance.model.FinanceRecord;
import com.example.finance.model.FinanceRecord.RecordType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MonthlyReportDataTest {

    static FinanceRecord op(long id, RecordType type, String caisse, long montant, String description,
                            LocalDate date, Long groupe, String membre) {
        return FinanceRecord.builder().id(id).typeRecord(type).caisseId(caisse)
                .montant(BigDecimal.valueOf(montant)).description(description)
                .dateOperation(date).groupeId(groupe).membreNom(membre).build();
    }

    static final YearMonth OCTOBRE = YearMonth.of(2026, 10);

    static List<FinanceRecord> operationsDOctobre() {
        return List.of(
                op(1, RecordType.TRANSACTION_CAISSE, "fonctionnement", 100_000, "depot", LocalDate.of(2026, 10, 2), 1L, null),
                op(2, RecordType.TRANSACTION_CAISSE, "fonctionnement", 30_000, "retrait", LocalDate.of(2026, 10, 5), 1L, null),
                op(3, RecordType.PAIEMENT_MEMBRE, "offrandes", 5_000, "dime", LocalDate.of(2026, 10, 6), 2L, "Jean Dupont"),
                op(4, RecordType.PAIEMENT_MEMBRE, "offrandes", 2_000, "dime", LocalDate.of(2026, 10, 7), 2L, "Marie Ngoma"),
                op(5, RecordType.PAIEMENT_MEMBRE, "offrandes", 1_500, "offrande", LocalDate.of(2026, 10, 8), 1L, "Jean Dupont"),
                op(6, RecordType.ENTREE_CAISSE, "basilique", 10_000, "Contribution", LocalDate.of(2026, 10, 31), 3L, "Paul Mba"),
                op(7, RecordType.SORTIE_CAISSE, "basilique", 4_000, "Ciment", LocalDate.of(2026, 10, 15), 3L, null),
                // Hors période : doit être ignorée
                op(8, RecordType.PAIEMENT_MEMBRE, "offrandes", 999_999, "dime", LocalDate.of(2026, 11, 1), 1L, "X"));
    }

    @Test
    void classeEntreesEtSortiesSelonLeTypeDOperation() {
        MonthlyReportData data = MonthlyReportData.build(OCTOBRE, OCTOBRE.atEndOfMonth(), operationsDOctobre(), List.of());

        // Entrées : dépôt 100 000 + paiements 8 500 + contribution 10 000
        assertThat(data.totalEntrees()).isEqualByComparingTo("118500");
        // Sorties : retrait 30 000 + sortie 4 000
        assertThat(data.totalSorties()).isEqualByComparingTo("34000");
        assertThat(data.solde()).isEqualByComparingTo("84500");
        assertThat(data.nombreOperations()).isEqualTo(7);
    }

    @Test
    void ventileParGroupeEtParCaisse() {
        MonthlyReportData data = MonthlyReportData.build(OCTOBRE, OCTOBRE.atEndOfMonth(), operationsDOctobre(), List.of());

        MonthlyReportData.Ligne jeunes = data.parGroupe().stream().filter(l -> l.libelle().equals("Jeunes")).findFirst().orElseThrow();
        assertThat(jeunes.entrees()).isEqualByComparingTo("101500");
        assertThat(jeunes.sorties()).isEqualByComparingTo("30000");

        MonthlyReportData.Ligne basilique = data.parCaisse().stream()
                .filter(l -> l.libelle().equals("Construction Basilique")).findFirst().orElseThrow();
        assertThat(basilique.solde()).isEqualByComparingTo("6000");
    }

    @Test
    void regroupeLesPaiementsDesMembresParType() {
        MonthlyReportData data = MonthlyReportData.build(OCTOBRE, OCTOBRE.atEndOfMonth(), operationsDOctobre(), List.of());

        assertThat(data.paiementsParType()).extracting(MonthlyReportData.LignePaiement::type)
                .containsExactly("Dîmes", "Offrandes");
        MonthlyReportData.LignePaiement dimes = data.paiementsParType().get(0);
        assertThat(dimes.nombre()).isEqualTo(2);
        assertThat(dimes.total()).isEqualByComparingTo("7000");
    }

    @Test
    void unMoisSansOperationDonneDesTotauxNuls() {
        MonthlyReportData data = MonthlyReportData.build(OCTOBRE, OCTOBRE.atEndOfMonth(), List.of(), null);

        assertThat(data.totalEntrees()).isEqualByComparingTo("0");
        assertThat(data.parGroupe()).isEmpty();
        assertThat(data.effectifs()).isNull();
    }

    @Test
    void lesOperationsSontTrieesParDate() {
        MonthlyReportData data = MonthlyReportData.build(OCTOBRE, OCTOBRE.atEndOfMonth(), operationsDOctobre(), List.of());
        assertThat(data.operations()).extracting(FinanceRecord::getId).containsExactly(1L, 2L, 3L, 4L, 5L, 7L, 6L);
    }
}
