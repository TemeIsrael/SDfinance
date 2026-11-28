package com.example.common.internal;

import org.springframework.core.env.Environment;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Protège les endpoints {@code /internal/**} réservés aux appels de service à service
 * (ex. : le finance-service qui demande à l'auth-service la liste des leaders).
 *
 * Ces endpoints ne sont pas exposés par Nginx et exigent en plus l'en-tête
 * {@code X-Internal-Token} contenant le secret partagé INTERNAL_API_TOKEN.
 */
@Component
public class InternalApiGuard {

    public static final String HEADER = "X-Internal-Token";

    private final byte[] expectedToken;

    public InternalApiGuard(Environment env) {
        String token = env.getProperty("internal.api-token");
        this.expectedToken = (token == null || token.isBlank()) ? null : token.getBytes(StandardCharsets.UTF_8);
    }

    /** Lève une erreur 403 si le jeton fourni est absent ou incorrect. */
    public void verify(String providedToken) {
        if (expectedToken == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "API interne désactivée : INTERNAL_API_TOKEN n'est pas configuré.");
        }
        if (providedToken == null
                || !MessageDigest.isEqual(expectedToken, providedToken.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Jeton interne invalide.");
        }
    }
}
