package com.example.auth.controller;

import com.example.auth.dto.AuthResponse;
import com.example.auth.dto.LoginRequest;
import com.example.auth.dto.RegisterRequest;
import com.example.auth.model.User;
import com.example.auth.service.LoginAttemptService;
import com.example.auth.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import com.example.common.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final LoginAttemptService loginAttempts;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {
        User user = userService.register(request.getUsername(), request.getPassword(),
                request.getRole(), request.getGroupeIds(), request.getPhotoUrl(), request.getEmail());
        String token = jwtUtil.generateToken(user.getUsername(), user.getRole().name(), user.getGroupeIds());
        return ResponseEntity.ok(AuthResponse.builder()
                .token(token)
                .username(user.getUsername())
                .role(user.getRole().name())
                .groupeIds(user.getGroupeIds())
                .build());
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpServletRequest http) {
        String ip = adresseClient(http);
        java.time.Duration attente = loginAttempts.attenteAvantTentative(request.getUsername(), ip);
        if (!attente.isZero()) {
            long minutes = Math.max(1, (attente.getSeconds() + 59) / 60);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .header("Retry-After", String.valueOf(attente.getSeconds()))
                    .body(java.util.Map.of("message", "Trop de tentatives de connexion échouées. Réessayez dans "
                            + minutes + (minutes > 1 ? " minutes." : " minute.")));
        }
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );
            User user = (User) authentication.getPrincipal();
            loginAttempts.succes(request.getUsername());
            
            if (request.getGroupe() != null && !request.getGroupe().isBlank()) {
                try {
                    Long selectedGroupeId = Long.parseLong(request.getGroupe().trim());
                    if (selectedGroupeId != 4L && user.getGroupeIds() != null && !user.getGroupeIds().isEmpty()) {
                        if (!user.getGroupeIds().contains(selectedGroupeId)) {
                            return ResponseEntity.status(401).body(java.util.Map.of("message", "Ce compte n'appartient pas au groupe sélectionné. Veuillez choisir le bon groupe."));
                        }
                    }
                } catch (NumberFormatException ignored) {}
            }

            String token = jwtUtil.generateToken(user.getUsername(), user.getRole().name(), user.getGroupeIds());
            return ResponseEntity.ok(AuthResponse.builder()
                    .token(token)
                    .username(user.getUsername())
                    .role(user.getRole().name())
                    .groupeIds(user.getGroupeIds())
                    .build());
        } catch (org.springframework.security.authentication.InternalAuthenticationServiceException
                 | org.springframework.security.authentication.BadCredentialsException e) {
            // Spring renvoie la même erreur pour un compte inexistant et un mauvais mot de passe :
            // on ne prétend donc pas savoir lequel des deux est faux.
            loginAttempts.echec(request.getUsername(), ip);
            return ResponseEntity.status(401).body(java.util.Map.of("message",
                    "Identifiant ou mot de passe incorrect. L'identifiant est votre nom d'utilisateur (« Prénom Nom ») ou votre e-mail."));
        } catch (Exception e) {
            return ResponseEntity.status(401).body(java.util.Map.of("message", "Échec de l'authentification."));
        }
    }

    /** Adresse du client : transmise par Nginx (X-Real-IP), sinon celle de la connexion. */
    private static String adresseClient(HttpServletRequest http) {
        String relayee = http.getHeader("X-Real-IP");
        return (relayee != null && !relayee.isBlank()) ? relayee.trim() : http.getRemoteAddr();
    }
}
