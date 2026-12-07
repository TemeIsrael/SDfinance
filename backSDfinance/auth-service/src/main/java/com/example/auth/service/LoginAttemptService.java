package com.example.auth.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limite les tentatives de connexion pour empêcher d'essayer des mots de passe en boucle.
 *
 * Deux compteurs d'échecs, sur une fenêtre glissante (15 min par défaut) :
 * - par identifiant saisi (5 échecs) : protège un compte précis ;
 * - par adresse IP (20 échecs) : freine celui qui essaie de nombreux comptes.
 * Au-delà, les tentatives sont refusées jusqu'à la fin de la fenêtre. Une connexion réussie
 * remet le compteur de l'identifiant à zéro. Les compteurs sont en mémoire : un redémarrage les efface.
 */
@Service
public class LoginAttemptService {

    private record Compteur(int echecs, Instant debut) {}

    private final Map<String, Compteur> parIdentifiant = new ConcurrentHashMap<>();
    private final Map<String, Compteur> parIp = new ConcurrentHashMap<>();

    private final Clock clock;
    private final int maxParIdentifiant;
    private final int maxParIp;
    private final Duration fenetre;

    @Autowired
    public LoginAttemptService(
            @Value("${security.login.max-echecs-identifiant:5}") int maxParIdentifiant,
            @Value("${security.login.max-echecs-ip:20}") int maxParIp,
            @Value("${security.login.fenetre-minutes:15}") long fenetreMinutes) {
        this(Clock.systemUTC(), maxParIdentifiant, maxParIp, Duration.ofMinutes(fenetreMinutes));
    }

    LoginAttemptService(Clock clock, int maxParIdentifiant, int maxParIp, Duration fenetre) {
        this.clock = clock;
        this.maxParIdentifiant = maxParIdentifiant;
        this.maxParIp = maxParIp;
        this.fenetre = fenetre;
    }

    /** Durée restante avant de pouvoir réessayer, ou {@link Duration#ZERO} si la tentative est permise. */
    public Duration attenteAvantTentative(String identifiant, String ip) {
        Instant maintenant = clock.instant();
        Duration attente = attente(parIdentifiant, cle(identifiant), maxParIdentifiant, maintenant);
        Duration attenteIp = attente(parIp, ip, maxParIp, maintenant);
        return attente.compareTo(attenteIp) >= 0 ? attente : attenteIp;
    }

    public void echec(String identifiant, String ip) {
        Instant maintenant = clock.instant();
        incrementer(parIdentifiant, cle(identifiant), maintenant);
        incrementer(parIp, ip, maintenant);
        if (parIdentifiant.size() + parIp.size() > 10_000) {
            purger(maintenant);
        }
    }

    public void succes(String identifiant) {
        String cle = cle(identifiant);
        if (cle != null) parIdentifiant.remove(cle);
    }

    private Duration attente(Map<String, Compteur> compteurs, String cle, int max, Instant maintenant) {
        if (cle == null) return Duration.ZERO;
        Compteur c = compteurs.get(cle);
        if (c == null || c.echecs() < max) return Duration.ZERO;
        Duration restante = Duration.between(maintenant, c.debut().plus(fenetre));
        if (restante.isNegative() || restante.isZero()) {
            compteurs.remove(cle, c);
            return Duration.ZERO;
        }
        return restante;
    }

    private void incrementer(Map<String, Compteur> compteurs, String cle, Instant maintenant) {
        if (cle == null) return;
        compteurs.compute(cle, (k, c) -> (c == null || expire(c, maintenant))
                ? new Compteur(1, maintenant)
                : new Compteur(c.echecs() + 1, c.debut()));
    }

    private boolean expire(Compteur c, Instant maintenant) {
        return !maintenant.isBefore(c.debut().plus(fenetre));
    }

    private void purger(Instant maintenant) {
        parIdentifiant.values().removeIf(c -> expire(c, maintenant));
        parIp.values().removeIf(c -> expire(c, maintenant));
    }

    /** Même compteur quelle que soit la casse ou les espaces autour de l'identifiant saisi. */
    private static String cle(String identifiant) {
        if (identifiant == null || identifiant.isBlank()) return null;
        return identifiant.trim().toLowerCase(Locale.ROOT);
    }
}
