package com.example.finance.report;

import com.example.finance.model.FinanceRecord;

import java.util.Map;

/**
 * Libellés lisibles pour le rapport.
 * Ils reprennent ceux du frontend (frontSDfinance/src/data/financeData.js) :
 * pensez à les garder synchronisés si vous ajoutez un groupe ou une caisse.
 */
public final class FinanceLabels {

    private static final Map<Long, String> GROUPES = Map.of(
            1L, "Jeunes",
            2L, "Femmes",
            3L, "Hommes",
            4L, "Aucun",
            5L, "Enfants");

    private static final Map<String, String> CAISSES = Map.of(
            "offrandes", "Caisse de l'église",
            "epargne", "Épargnes personnelles",
            "basilique", "Construction Basilique",
            "fonctionnement", "Fonctionnement",
            "specifique", "Caisses spécifiques");

    private static final Map<String, String> TYPES_PAIEMENT = Map.of(
            "dime", "Dîmes",
            "offrande", "Offrandes",
            "action de grace", "Actions de grâce");

    private FinanceLabels() {
    }

    public static String groupe(Long groupeId) {
        if (groupeId == null) {
            return "Sans groupe";
        }
        return GROUPES.getOrDefault(groupeId, "Groupe " + groupeId);
    }

    public static String caisse(String caisseId) {
        if (caisseId == null || caisseId.isBlank()) {
            return "Non précisée";
        }
        return CAISSES.getOrDefault(caisseId, caisseId);
    }

    public static String typePaiement(String type) {
        if (type == null || type.isBlank()) {
            return "Autre";
        }
        return TYPES_PAIEMENT.getOrDefault(type.trim().toLowerCase(), type);
    }

    public static String typeOperation(FinanceRecord record) {
        return switch (record.getTypeRecord()) {
            case TRANSACTION_CAISSE -> "retrait".equalsIgnoreCase(record.getDescription()) ? "Retrait" : "Dépôt";
            case PAIEMENT_MEMBRE -> "Paiement membre";
            case ENTREE_CAISSE -> "Contribution";
            case SORTIE_CAISSE -> "Sortie de caisse";
        };
    }
}
