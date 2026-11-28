package com.example.common.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NameMatcherTest {

    @Test
    void ignoreLaCasseLesAccentsEtLesEspaces() {
        assertThat(NameMatcher.normalize("  ÉLOÏSE   Ngoma ")).isEqualTo("eloise ngoma");
        assertThat(NameMatcher.matches("eloise", "NGOMA", "Éloïse")).isTrue();
    }

    @Test
    void trouveQuelleQueSoitLOrdreNomPrenom() {
        assertThat(NameMatcher.matches("Jean Dupont", "Dupont", "Jean")).isTrue();
        assertThat(NameMatcher.matches("Dupont Jean", "Dupont", "Jean")).isTrue();
    }

    @Test
    void accepteUnDebutDeNom() {
        assertThat(NameMatcher.matches("dup", "Dupont", "Jean")).isTrue();
    }

    @Test
    void chaqueMotDoitCorrespondre() {
        assertThat(NameMatcher.matches("Jean Martin", "Dupont", "Jean")).isFalse();
    }

    @Test
    void uneRechercheVideTrouveTout() {
        assertThat(NameMatcher.matches(null, "Dupont", "Jean")).isTrue();
        assertThat(NameMatcher.matches("  ", "Dupont", "Jean")).isTrue();
    }
}
