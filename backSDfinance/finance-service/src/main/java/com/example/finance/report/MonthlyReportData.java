package com.example.finance.report;

import com.example.finance.client.InternalServicesClient.GroupCount;
import com.example.finance.model.FinanceRecord;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Function;

/**
 * Contenu chiffré d'un rapport mensuel, calculé à partir des opérations du mois.
 * Classe sans dépendance (ni base, ni réseau) : facile à tester.
 *
 * @param effectifs effectifs par groupe ; {@code null} si le member-service n'a pas répondu
 * @param arreteAu  date d'arrêt des comptes (fin du mois, ou aujourd'hui pour le mois en cours)
 */
public record MonthlyReportData(
        YearMonth periode,
        LocalDate arreteAu,
        BigDecimal totalEntrees,
        BigDecimal totalSorties,
        List<Ligne> parGroupe,
        List<Ligne> parCaisse,
        List<LignePaiement> paiementsParType,
        List<GroupCount> effectifs,
        List<FinanceRecord> operations) {

    /** Une ligne entrées / sorties (par groupe ou par caisse) */
    public record Ligne(String libelle, BigDecimal entrees, BigDecimal sorties) {
        public BigDecimal solde() {
            return entrees.subtract(sorties);
        }
    }

    /** Paiements des membres regroupés par type (dîme, offrande, action de grâce) */
    public record LignePaiement(String type, int nombre, BigDecimal total) {
    }

    public BigDecimal solde() {
        return totalEntrees.subtract(totalSorties);
    }

    public int nombreOperations() {
        return operations.size();
    }

    /** Vrai si l'opération fait sortir de l'argent d'une caisse. */
    public static boolean isSortie(FinanceRecord r) {
        return switch (r.getTypeRecord()) {
            case SORTIE_CAISSE -> true;
            case TRANSACTION_CAISSE -> "retrait".equalsIgnoreCase(r.getDescription());
            case PAIEMENT_MEMBRE, ENTREE_CAISSE -> false;
        };
    }

    public static MonthlyReportData build(YearMonth periode, LocalDate arreteAu,
                                          List<FinanceRecord> records, List<GroupCount> effectifs) {
        List<FinanceRecord> operations = records.stream()
                .filter(r -> r.getDateOperation() != null && YearMonth.from(r.getDateOperation()).equals(periode))
                .sorted(Comparator.comparing(FinanceRecord::getDateOperation)
                        .thenComparing(r -> r.getId() == null ? 0L : r.getId()))
                .toList();

        BigDecimal entrees = sum(operations.stream().filter(r -> !isSortie(r)).toList());
        BigDecimal sorties = sum(operations.stream().filter(MonthlyReportData::isSortie).toList());

        List<Ligne> parGroupe = lignes(operations, r -> FinanceLabels.groupe(r.getGroupeId()));
        List<Ligne> parCaisse = lignes(operations, r -> FinanceLabels.caisse(r.getCaisseId()));

        Map<String, List<FinanceRecord>> paiements = new TreeMap<>();
        operations.stream()
                .filter(r -> r.getTypeRecord() == FinanceRecord.RecordType.PAIEMENT_MEMBRE)
                .forEach(r -> paiements.computeIfAbsent(FinanceLabels.typePaiement(r.getDescription()),
                        k -> new ArrayList<>()).add(r));
        List<LignePaiement> paiementsParType = paiements.entrySet().stream()
                .map(e -> new LignePaiement(e.getKey(), e.getValue().size(), sum(e.getValue())))
                .toList();

        return new MonthlyReportData(periode, arreteAu, entrees, sorties, parGroupe, parCaisse,
                paiementsParType, effectifs, operations);
    }

    private static List<Ligne> lignes(List<FinanceRecord> operations, Function<FinanceRecord, String> cle) {
        Map<String, BigDecimal[]> acc = new TreeMap<>();
        for (FinanceRecord r : operations) {
            BigDecimal[] es = acc.computeIfAbsent(cle.apply(r), k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            int idx = isSortie(r) ? 1 : 0;
            es[idx] = es[idx].add(montant(r));
        }
        return acc.entrySet().stream()
                .map(e -> new Ligne(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .toList();
    }

    private static BigDecimal sum(List<FinanceRecord> records) {
        return records.stream().map(MonthlyReportData::montant).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal montant(FinanceRecord r) {
        return r.getMontant() == null ? BigDecimal.ZERO : r.getMontant();
    }
}
