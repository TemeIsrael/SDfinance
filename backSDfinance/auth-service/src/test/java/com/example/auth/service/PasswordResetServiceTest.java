package com.example.auth.service;

import com.example.auth.model.PasswordResetToken;
import com.example.auth.model.User;
import com.example.auth.repository.PasswordResetTokenRepository;
import com.example.auth.repository.UserRepository;
import com.example.common.model.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PasswordResetServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-07T10:00:00Z");
    private static final LocalDateTime NOW = LocalDateTime.ofInstant(MAINTENANT, ZoneOffset.UTC);

    private UserService userService;
    private UserRepository userRepository;
    private PasswordResetTokenRepository tokenRepository;
    private PasswordResetMailer mailer;
    private LoginAttemptService loginAttempts;
    private PasswordResetService service;

    private final User jean = User.builder().id(7L).username("Jean Dupont").email("jean@example.org")
            .role(UserRole.PRESIDENT).enabled(true).passwordHash("ancien").build();

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        userRepository = mock(UserRepository.class);
        tokenRepository = mock(PasswordResetTokenRepository.class);
        mailer = mock(PasswordResetMailer.class);
        loginAttempts = mock(LoginAttemptService.class);
        service = new PasswordResetService(userService, userRepository, tokenRepository, mailer, loginAttempts,
                Duration.ofMinutes(60), Clock.fixed(MAINTENANT, ZoneOffset.UTC));
        when(tokenRepository.findFirstByUserIdOrderByCreatedAtDesc(anyLong())).thenReturn(Optional.empty());
    }

    @Test
    void envoieUnLienAUsageUniqueDontSeuleLEmpreinteEstStockee() {
        when(userService.findByIdentifiant("jean@example.org")).thenReturn(Optional.of(jean));

        service.demander("jean@example.org");

        ArgumentCaptor<PasswordResetToken> enregistre = ArgumentCaptor.forClass(PasswordResetToken.class);
        ArgumentCaptor<String> jeton = ArgumentCaptor.forClass(String.class);
        verify(tokenRepository).deleteByUserId(7L);
        verify(tokenRepository).save(enregistre.capture());
        verify(mailer).envoyer(eq("jean@example.org"), eq("Jean Dupont"), jeton.capture(), eq(60L));

        assertThat(jeton.getValue()).hasSizeGreaterThanOrEqualTo(40);
        assertThat(enregistre.getValue().getTokenHash())
                .isEqualTo(PasswordResetService.empreinte(jeton.getValue()))
                .isNotEqualTo(jeton.getValue());
        assertThat(enregistre.getValue().getExpiresAt()).isEqualTo(NOW.plusHours(1));
    }

    @Test
    void neRevelePasQuUnCompteNExistePas() {
        when(userService.findByIdentifiant("inconnu")).thenReturn(Optional.empty());
        service.demander("inconnu"); // aucune exception : la réponse HTTP sera identique
        verify(tokenRepository, never()).save(any());
        verify(mailer, never()).envoyer(anyString(), anyString(), anyString(), anyLong());
    }

    @Test
    void rienNEstEnvoyeSansAdresseEmailNiPourUnCompteDesactive() {
        User sansEmail = User.builder().id(8L).username("Paul").enabled(true).role(UserRole.MEMBRE).build();
        User desactive = User.builder().id(9L).username("Luc").email("luc@example.org").enabled(false)
                .role(UserRole.MEMBRE).build();
        when(userService.findByIdentifiant("Paul")).thenReturn(Optional.of(sansEmail));
        when(userService.findByIdentifiant("Luc")).thenReturn(Optional.of(desactive));

        service.demander("Paul");
        service.demander("Luc");

        verify(mailer, never()).envoyer(anyString(), anyString(), anyString(), anyLong());
    }

    @Test
    void uneSeuleDemandeParMinute() {
        when(userService.findByIdentifiant("Jean Dupont")).thenReturn(Optional.of(jean));
        when(tokenRepository.findFirstByUserIdOrderByCreatedAtDesc(7L)).thenReturn(Optional.of(
                PasswordResetToken.builder().createdAt(NOW.minusSeconds(30)).build()));

        service.demander("Jean Dupont");

        verify(mailer, never()).envoyer(anyString(), anyString(), anyString(), anyLong());
    }

    @Test
    void changeLeMotDePasseInvalideLeLienEtDebloqueLaConnexion() {
        when(tokenRepository.findByTokenHash(PasswordResetService.empreinte("jeton-valide"))).thenReturn(Optional.of(
                PasswordResetToken.builder().userId(7L).createdAt(NOW).expiresAt(NOW.plusMinutes(30)).build()));
        when(userRepository.findById(7L)).thenReturn(Optional.of(jean));

        service.reinitialiser("jeton-valide", "nouveau-mdp-solide");

        verify(userService).changerMotDePasse(jean, "nouveau-mdp-solide");
        verify(tokenRepository).deleteByUserId(7L);
        verify(loginAttempts).succes("Jean Dupont");
        verify(loginAttempts).succes("jean@example.org");
    }

    @Test
    void refuseUnLienExpireDejaUtiliseOuInconnu() {
        when(tokenRepository.findByTokenHash(PasswordResetService.empreinte("expire"))).thenReturn(Optional.of(
                PasswordResetToken.builder().userId(7L).expiresAt(NOW.minusSeconds(1)).build()));
        when(tokenRepository.findByTokenHash(PasswordResetService.empreinte("utilise"))).thenReturn(Optional.of(
                PasswordResetToken.builder().userId(7L).expiresAt(NOW.plusMinutes(30)).usedAt(NOW).build()));
        when(tokenRepository.findByTokenHash(PasswordResetService.empreinte("inconnu"))).thenReturn(Optional.empty());

        for (String jeton : new String[] {"expire", "utilise", "inconnu", ""}) {
            assertThatThrownBy(() -> service.reinitialiser(jeton, "nouveau-mdp-solide"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage(PasswordResetService.LIEN_INVALIDE);
        }
        verify(userService, never()).changerMotDePasse(any(), anyString());
    }

    @Test
    void exigeAuMoinsHuitCaracteres() {
        assertThatThrownBy(() -> service.reinitialiser("jeton", "court"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("8 caractères");
        verify(tokenRepository, never()).findByTokenHash(anyString());
    }
}
