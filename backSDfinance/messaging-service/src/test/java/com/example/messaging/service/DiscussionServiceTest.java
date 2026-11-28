package com.example.messaging.service;

import com.example.common.exception.NotFoundException;
import com.example.messaging.client.AuthDirectoryClient;
import com.example.messaging.client.AuthDirectoryClient.Account;
import com.example.messaging.model.Discussion;
import com.example.messaging.repository.DiscussionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class DiscussionServiceTest {

    private DiscussionRepository repository;
    private AuthDirectoryClient directory;
    private DiscussionService service;

    private final Discussion generale = Discussion.builder().id(1L).isGlobal(true)
            .ownerUsername("global").counterpartUsername("global").build();
    private final Discussion privee = Discussion.builder().id(2L)
            .ownerUsername("Jean Dupont").counterpartUsername("Marie Ngoma").build();

    @BeforeEach
    void setUp() {
        repository = mock(DiscussionRepository.class);
        directory = mock(AuthDirectoryClient.class);
        service = new DiscussionService(repository, directory);
        when(repository.save(any(Discussion.class))).thenAnswer(inv -> inv.getArgument(0));
        when(directory.activeAccounts()).thenReturn(List.of(
                new Account("Jean Dupont", "MEMBRE"), new Account("Marie Ngoma", "PRESIDENT"), new Account("Paul Mba", "LEADER")));
    }

    @Test
    void seulsLesParticipantsAccedentAUneConversationPrivee() {
        assertThat(DiscussionService.canAccess(privee, "Jean Dupont")).isTrue();
        assertThat(DiscussionService.canAccess(privee, "Marie Ngoma")).isTrue();
        assertThat(DiscussionService.canAccess(privee, "Paul Mba")).isFalse();
        assertThat(DiscussionService.canAccess(generale, "Paul Mba")).isTrue();

        when(repository.findById(2L)).thenReturn(Optional.of(privee));
        assertThatThrownBy(() -> service.requireAccess(2L, "Paul Mba")).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void retrouveLaConversationExistanteDansLesDeuxSens() {
        when(repository.findPrivateBetween("Marie Ngoma", "Jean Dupont")).thenReturn(Optional.of(privee));

        assertThat(service.openPrivate("Marie Ngoma", "Jean Dupont")).isSameAs(privee);
        verify(repository, never()).save(any());
    }

    @Test
    void creeUneConversationAvecLeNomExactDuCompte() {
        when(repository.findPrivateBetween(any(), any())).thenReturn(Optional.empty());

        Discussion d = service.openPrivate("Jean Dupont", "paul mba");

        assertThat(d.getOwnerUsername()).isEqualTo("Jean Dupont");
        assertThat(d.getCounterpartUsername()).isEqualTo("Paul Mba");
        assertThat(d.getIsGlobal()).isNull(); // null = conversation privée (colonne unique)
    }

    @Test
    void refuseUnCompteInconnuOuSoiMeme() {
        when(repository.findPrivateBetween(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.openPrivate("Jean Dupont", "Inconnu")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.openPrivate("Jean Dupont", "jean dupont")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lesContactsExcluentLUtilisateurCourant() {
        assertThat(service.contacts("Jean Dupont")).containsExactly("Marie Ngoma", "Paul Mba");
    }

    @Test
    void afficheLeNomDeLAutreParticipant() {
        assertThat(DiscussionService.interlocutor(privee, "Jean Dupont")).isEqualTo("Marie Ngoma");
        assertThat(DiscussionService.interlocutor(privee, "Marie Ngoma")).isEqualTo("Jean Dupont");
        assertThat(DiscussionService.interlocutor(generale, "Jean Dupont")).isEqualTo("Discussion générale");
    }
}
