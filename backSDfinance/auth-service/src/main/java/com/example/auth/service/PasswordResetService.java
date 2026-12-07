package com.example.auth.service;

import com.example.auth.model.PasswordResetToken;
import com.example.auth.model.User;
import com.example.auth.repository.PasswordResetTokenRepository;
import com.example.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/**
 * « Mot de passe oublié ».
 *
 * 1. {@link #demander} : si l'identifiant (nom d'utilisateur ou e-mail) désigne un compte actif
 *    qui a une adresse e-mail, un lien à usage unique lui est envoyé. La réponse est la même dans
 *    tous les cas, pour ne pas révéler quels comptes existent.
 * 2. {@link #reinitialiser} : le jeton du lien permet de choisir un nouveau mot de passe, une seule fois.
 *
 * Seule l'empreinte SHA-256 du jeton est stockée. Une nouvelle demande annule le lien précédent,
 * et une seule demande par minute et par compte est prise en compte (pas d'avalanche d'e-mails).
 */
@Service
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);

    public static final int LONGUEUR_MIN = 8;
    static final Duration DELAI_ENTRE_DEMANDES = Duration.ofMinutes(1);
    static final String LIEN_INVALIDE =
            "Ce lien de réinitialisation est invalide, a expiré ou a déjà servi. Faites une nouvelle demande.";

    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordResetMailer mailer;
    private final LoginAttemptService loginAttempts;
    private final Duration validite;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Autowired
    public PasswordResetService(UserService userService, UserRepository userRepository,
                                PasswordResetTokenRepository tokenRepository, PasswordResetMailer mailer,
                                LoginAttemptService loginAttempts,
                                @Value("${password-reset.validite-minutes:60}") long validiteMinutes) {
        this(userService, userRepository, tokenRepository, mailer, loginAttempts,
                Duration.ofMinutes(validiteMinutes), Clock.systemUTC());
    }

    PasswordResetService(UserService userService, UserRepository userRepository,
                         PasswordResetTokenRepository tokenRepository, PasswordResetMailer mailer,
                         LoginAttemptService loginAttempts, Duration validite, Clock clock) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.mailer = mailer;
        this.loginAttempts = loginAttempts;
        this.validite = validite;
        this.clock = clock;
    }

    @Transactional
    public void demander(String identifiant) {
        User user = userService.findByIdentifiant(identifiant).orElse(null);
        if (user == null || !user.isEnabled()) {
            log.info("Mot de passe oublié : aucun compte actif pour l'identifiant saisi");
            return;
        }
        if (user.getEmail() == null || user.getEmail().isBlank()) {
            log.warn("Mot de passe oublié : le compte « {} » n'a pas d'adresse e-mail", user.getUsername());
            return;
        }
        LocalDateTime maintenant = LocalDateTime.now(clock);
        boolean demandeRecente = tokenRepository.findFirstByUserIdOrderByCreatedAtDesc(user.getId())
                .map(t -> t.getCreatedAt().isAfter(maintenant.minus(DELAI_ENTRE_DEMANDES)))
                .orElse(false);
        if (demandeRecente) {
            log.info("Mot de passe oublié : demande ignorée pour « {} » (une demande date de moins d'une minute)",
                    user.getUsername());
            return;
        }

        String jeton = nouveauJeton();
        tokenRepository.deleteByUserId(user.getId()); // l'ancien lien ne sert plus
        tokenRepository.save(PasswordResetToken.builder()
                .userId(user.getId())
                .tokenHash(empreinte(jeton))
                .createdAt(maintenant)
                .expiresAt(maintenant.plus(validite))
                .build());
        mailer.envoyer(user.getEmail(), user.getUsername(), jeton, validite.toMinutes());
    }

    @Transactional
    public void reinitialiser(String jeton, String nouveauMotDePasse) {
        if (nouveauMotDePasse == null || nouveauMotDePasse.length() < LONGUEUR_MIN) {
            throw new IllegalArgumentException(
                    "Le nouveau mot de passe doit contenir au moins " + LONGUEUR_MIN + " caractères.");
        }
        if (jeton == null || jeton.isBlank()) {
            throw new IllegalArgumentException(LIEN_INVALIDE);
        }
        LocalDateTime maintenant = LocalDateTime.now(clock);
        PasswordResetToken token = tokenRepository.findByTokenHash(empreinte(jeton.trim()))
                .filter(t -> t.getUsedAt() == null && t.getExpiresAt().isAfter(maintenant))
                .orElseThrow(() -> new IllegalArgumentException(LIEN_INVALIDE));
        User user = userRepository.findById(token.getUserId())
                .filter(User::isEnabled)
                .orElseThrow(() -> new IllegalArgumentException(LIEN_INVALIDE));

        userService.changerMotDePasse(user, nouveauMotDePasse);
        tokenRepository.deleteByUserId(user.getId()); // lien à usage unique
        // Le titulaire a prouvé son identité : on lève un éventuel blocage de connexion
        loginAttempts.succes(user.getUsername());
        loginAttempts.succes(user.getEmail());
        log.info("Mot de passe réinitialisé pour le compte « {} »", user.getUsername());
    }

    /** Supprime chaque nuit les liens expirés depuis plus d'un jour. */
    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void purgerLiensExpires() {
        int supprimes = tokenRepository.deleteExpiredBefore(LocalDateTime.now(clock).minusDays(1));
        if (supprimes > 0) log.info("{} lien(s) de réinitialisation expiré(s) supprimé(s)", supprimes);
    }

    /** 32 octets aléatoires, encodés pour pouvoir figurer dans une URL. */
    private String nouveauJeton() {
        byte[] octets = new byte[32];
        random.nextBytes(octets);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
    }

    static String empreinte(String jeton) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(jeton.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
