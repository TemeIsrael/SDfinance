package com.example.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Envoie l'e-mail contenant le lien de réinitialisation.
 * L'envoi se fait en arrière-plan : la réponse à la demande arrive aussi vite, que le compte existe ou non,
 * et une panne du serveur d'e-mail n'est pas révélée à celui qui fait la demande (elle est journalisée).
 */
@Component
public class PasswordResetMailer {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetMailer.class);

    private final JavaMailSender mailSender;
    private final String from;
    private final String appUrl;

    public PasswordResetMailer(JavaMailSender mailSender,
                               @Value("${password-reset.mail-from}") String from,
                               @Value("${password-reset.app-url}") String appUrl) {
        this.mailSender = mailSender;
        this.from = from;
        this.appUrl = appUrl.endsWith("/") ? appUrl.substring(0, appUrl.length() - 1) : appUrl;
    }

    /** Lien ouvert depuis l'e-mail : page de saisie du nouveau mot de passe. */
    String lien(String jeton) {
        return appUrl + "/reinitialisation?jeton=" + jeton;
    }

    @Async
    public void envoyer(String destinataire, String username, String jeton, long validiteMinutes) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(destinataire);
        message.setSubject("SDfinance : réinitialisation de votre mot de passe");
        message.setText("""
                Bonjour %s,

                Une demande de réinitialisation du mot de passe de votre compte SDfinance a été faite.
                Pour choisir un nouveau mot de passe, ouvrez ce lien :

                %s

                Ce lien est valable %d minutes et ne peut servir qu'une fois.

                Si vous n'êtes pas à l'origine de cette demande, ignorez cet e-mail :
                votre mot de passe actuel reste inchangé.
                """.formatted(username, lien(jeton), validiteMinutes));
        try {
            mailSender.send(message);
            log.info("E-mail de réinitialisation envoyé au compte « {} »", username);
        } catch (Exception e) {
            log.error("Échec de l'envoi de l'e-mail de réinitialisation au compte « {} » : {}", username, e.getMessage());
        }
    }
}
