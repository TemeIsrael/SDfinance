package com.example.member.service;

import com.example.common.exception.NotFoundException;
import com.example.common.model.UserRole;
import com.example.common.security.SecurityContextHelper;
import com.example.member.dto.AnnuaireEntryDto;
import com.example.member.model.Member;
import com.example.member.model.Sexe;
import com.example.member.model.StatutMembre;
import com.example.member.repository.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MemberServiceTest {

    private MemberRepository repository;
    private SecurityContextHelper security;
    private MemberService service;

    private static Member member(long id, String nom, String prenom, long groupe, String username) {
        return Member.builder().id(id).nom(nom).prenom(prenom).groupeId(groupe).username(username)
                .sexe(Sexe.H).statut(StatutMembre.ACTIF).build();
    }

    @BeforeEach
    void setUp() {
        repository = mock(MemberRepository.class);
        security = mock(SecurityContextHelper.class);
        service = new MemberService(repository, security);
        when(repository.save(any(Member.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void lAnnuaireRetrouveUnMembreParSonNomDansLesGroupesDeLUtilisateur() {
        when(security.isLeader()).thenReturn(false);
        when(security.getCurrentGroupIds()).thenReturn(List.of(1L));
        when(repository.findByGroupeIdIn(List.of(1L))).thenReturn(List.of(
                member(1, "Dupont", "Jean", 1, null),
                member(2, "Ngoma", "Éloïse", 1, "Éloïse Ngoma")));

        List<AnnuaireEntryDto> result = service.searchAnnuaire("eloise");

        assertThat(result).extracting(AnnuaireEntryDto::getId).containsExactly(2L);
        assertThat(result.get(0).getUsername()).isEqualTo("Éloïse Ngoma");
        verify(repository, never()).findAll(any(org.springframework.data.domain.Sort.class));
    }

    @Test
    void lAnnuaireEstRefuseALAdmin() {
        doThrow(new AccessDeniedException("admin")).when(security).requireNotAdmin();
        assertThatThrownBy(() -> service.searchAnnuaire("x")).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void lePresidentRattacheUnCompteAUnMembreDeSonGroupe() {
        when(security.getCurrentRole()).thenReturn(UserRole.PRESIDENT);
        Member m = member(5, "Dupont", "Jean", 1, null);
        when(repository.findById(5L)).thenReturn(Optional.of(m));
        when(repository.findByUsername("Jean Dupont")).thenReturn(Optional.empty());

        assertThat(service.linkAccount(5L, "  Jean Dupont ").getUsername()).isEqualTo("Jean Dupont");
        verify(security).requireGroupeAccess(1L);
    }

    @Test
    void unCompteNePeutEtreRattacheQuAUnSeulMembre() {
        when(security.getCurrentRole()).thenReturn(UserRole.LEADER);
        when(repository.findById(5L)).thenReturn(Optional.of(member(5, "Dupont", "Jean", 1, null)));
        when(repository.findByUsername("Jean Dupont")).thenReturn(Optional.of(member(9, "Dupont", "Jean", 2, "Jean Dupont")));

        assertThatThrownBy(() -> service.linkAccount(5L, "Jean Dupont"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("déjà rattaché");
    }

    @Test
    void unNomVideDetacheLeCompte() {
        when(security.getCurrentRole()).thenReturn(UserRole.LEADER);
        when(repository.findById(5L)).thenReturn(Optional.of(member(5, "Dupont", "Jean", 1, "Jean Dupont")));

        assertThat(service.linkAccount(5L, " ").getUsername()).isNull();
    }

    @Test
    void unTresorierNePeutPasRattacherDeCompte() {
        when(security.getCurrentRole()).thenReturn(UserRole.TRESORIER_CAISSIER);
        assertThatThrownBy(() -> service.linkAccount(5L, "x")).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void unMembreInexistantDonneUne404() {
        when(security.getCurrentRole()).thenReturn(UserRole.LEADER);
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.linkAccount(99L, "x")).isInstanceOf(NotFoundException.class);
    }
}
