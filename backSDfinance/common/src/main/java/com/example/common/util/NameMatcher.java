package com.example.common.util;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Recherche de personnes par nom, tolérante :
 * insensible à la casse, aux accents et à l'ordre « nom prénom » / « prénom nom ».
 */
public final class NameMatcher {

    private NameMatcher() {
    }

    /** Minuscules, sans accents, espaces multiples réduits. */
    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String noAccents = Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccents.toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
    }

    /**
     * Vrai si la recherche est vide, ou si chacun de ses mots apparaît dans le nom ou le prénom.
     * Ex. : « jean dup » trouve « DUPONT Jean » ; « Éloïse » trouve « eloise ».
     */
    public static boolean matches(String query, String nom, String prenom) {
        String q = normalize(query);
        if (q.isEmpty()) {
            return true;
        }
        String full = normalize(nom) + " " + normalize(prenom);
        for (String word : q.split(" ")) {
            if (!full.contains(word)) {
                return false;
            }
        }
        return true;
    }
}
