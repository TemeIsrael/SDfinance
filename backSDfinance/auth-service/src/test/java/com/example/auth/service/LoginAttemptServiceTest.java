package com.example.auth.service;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LoginAttemptServiceTest {

    /** Horloge que le test fait avancer à la main. */
    private static final class HorlogeReglable extends Clock {
        private Instant maintenant = Instant.parse("2026-12-07T10:00:00Z");
        void avancer(Duration d) { maintenant = maintenant.plus(d); }
        @Override public Instant instant() { return maintenant; }
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
    }

    private final HorlogeReglable horloge = new HorlogeReglable();
    private final LoginAttemptService service = new LoginAttemptService(horloge, 5, 20, Duration.ofMinutes(15));

    private void echouer(String identifiant, String ip, int fois) {
        for (int i = 0; i < fois; i++) service.echec(identifiant, ip);
    }

    @Test
    void bloqueLIdentifiantApresCinqEchecs() {
        echouer("Jean Dupont", "10.0.0.1", 4);
        assertThat(service.attenteAvantTentative("Jean Dupont", "10.0.0.1")).isZero();

        service.echec("Jean Dupont", "10.0.0.1");
        assertThat(service.attenteAvantTentative("Jean Dupont", "10.0.0.1")).isEqualTo(Duration.ofMinutes(15));
        // Depuis une autre adresse aussi : c'est le compte qui est protégé
        assertThat(service.attenteAvantTentative("Jean Dupont", "10.0.0.2")).isPositive();
    }

    @Test
    void ignoreLaCasseEtLesEspacesDeLIdentifiant() {
        echouer("Jean Dupont", "10.0.0.1", 5);
        assertThat(service.attenteAvantTentative("  JEAN DUPONT ", "10.0.0.9")).isPositive();
    }

    @Test
    void debloqueALaFinDeLaFenetre() {
        echouer("Jean Dupont", "10.0.0.1", 5);
        horloge.avancer(Duration.ofMinutes(10));
        assertThat(service.attenteAvantTentative("Jean Dupont", "10.0.0.1")).isEqualTo(Duration.ofMinutes(5));

        horloge.avancer(Duration.ofMinutes(5));
        assertThat(service.attenteAvantTentative("Jean Dupont", "10.0.0.1")).isZero();
        // Un nouvel échec repart d'un compteur neuf
        service.echec("Jean Dupont", "10.0.0.1");
        assertThat(service.attenteAvantTentative("Jean Dupont", "10.0.0.1")).isZero();
    }

    @Test
    void uneConnexionReussieRemetLeCompteurAZero() {
        echouer("Jean Dupont", "10.0.0.1", 4);
        service.succes("jean dupont");
        echouer("Jean Dupont", "10.0.0.1", 4);
        assertThat(service.attenteAvantTentative("Jean Dupont", "10.0.0.1")).isZero();
    }

    @Test
    void bloqueLAdresseQuiEssaieDeNombreuxComptes() {
        for (int i = 0; i < 20; i++) service.echec("compte" + i, "10.0.0.66");
        assertThat(service.attenteAvantTentative("compte-jamais-essaye", "10.0.0.66")).isPositive();
        assertThat(service.attenteAvantTentative("compte-jamais-essaye", "10.0.0.67")).isZero();
    }

    @Test
    void identifiantVideNeBloquePersonne() {
        echouer("", "10.0.0.1", 5);
        assertThat(service.attenteAvantTentative("", "10.0.0.2")).isZero();
        assertThat(service.attenteAvantTentative(null, "10.0.0.2")).isZero();
    }
}
