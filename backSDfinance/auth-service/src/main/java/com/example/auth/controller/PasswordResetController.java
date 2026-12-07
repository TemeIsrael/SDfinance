package com.example.auth.controller;

import com.example.auth.service.PasswordResetService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** « Mot de passe oublié » : accessible sans être connecté (couvert par /api/auth/** dans SecurityConfig). */
@RestController
@RequestMapping("/api/auth/mot-de-passe")
@RequiredArgsConstructor
public class PasswordResetController {

    public record DemandeRequest(String identifiant) {}

    public record ReinitialisationRequest(String jeton, String motDePasse) {}

    private final PasswordResetService passwordResetService;

    /** Toujours la même réponse : elle ne doit pas révéler si le compte existe ni s'il a un e-mail. */
    @PostMapping("/oublie")
    public Map<String, String> demander(@RequestBody DemandeRequest request) {
        passwordResetService.demander(request.identifiant());
        return Map.of("message", "Si un compte correspond et qu'il a une adresse e-mail, un lien de "
                + "réinitialisation vient d'y être envoyé. Pensez à regarder dans les courriers indésirables.");
    }

    @PostMapping("/reinitialisation")
    public Map<String, String> reinitialiser(@RequestBody ReinitialisationRequest request) {
        passwordResetService.reinitialiser(request.jeton(), request.motDePasse());
        return Map.of("message", "Votre mot de passe a été modifié. Vous pouvez vous connecter.");
    }
}
