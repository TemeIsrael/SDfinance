package com.example.member.service;

import com.example.common.exception.NotFoundException;
import com.example.common.model.UserRole;
import com.example.common.security.SecurityContextHelper;
import com.example.common.util.NameMatcher;
import com.example.member.dto.AnnuaireEntryDto;
import com.example.member.dto.CreateMemberRequest;
import com.example.member.dto.MemberDto;
import com.example.member.dto.MemberSummaryDto;
import com.example.member.dto.UpdateMemberRequest;
import com.example.member.model.Member;
import com.example.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final SecurityContextHelper securityHelper;

    public List<MemberDto> getAllMembers() {
        UserRole role = securityHelper.getCurrentRole();

        // ADMIN, TRESORIER, MEMBRE n'ont pas accès à la liste complète des fiches membres
        if (role == UserRole.ADMIN || role == UserRole.TRESORIER_CAISSIER || role == UserRole.MEMBRE) {
            throw new AccessDeniedException("Accès refusé aux données membres");
        }
        return scopedMembers().stream().map(this::toDto).toList();
    }

    /**
     * Annuaire : retrouver un membre à partir de son nom (recherche tolérante aux accents,
     * à la casse et à l'ordre nom/prénom). Limité aux groupes de l'utilisateur, sauf pour le LEADER.
     */
    public List<AnnuaireEntryDto> searchAnnuaire(String query) {
        securityHelper.requireNotAdmin();
        return scopedMembers().stream()
                .filter(m -> NameMatcher.matches(query, m.getNom(), m.getPrenom()))
                .map(m -> AnnuaireEntryDto.builder()
                        .id(m.getId())
                        .nom(m.getNom())
                        .prenom(m.getPrenom())
                        .groupeId(m.getGroupeId())
                        .username(m.getUsername())
                        .build())
                .toList();
    }

    /** Vue sommaire pour le LEADER — une seule requête agrégée */
    public List<MemberSummaryDto> getMembersSummary() {
        securityHelper.requireRole(UserRole.LEADER);
        return memberRepository.findMemberCountByGroupe();
    }

    public MemberDto getMemberById(Long id) {
        Member member = findOrThrow(id);
        securityHelper.requireGroupeAccess(member.getGroupeId());
        return toDto(member);
    }

    @Transactional
    public MemberDto createMember(CreateMemberRequest request) {
        // Seul le PRESIDENT peut créer des membres, et uniquement dans ses groupes
        securityHelper.requireRole(UserRole.PRESIDENT);
        securityHelper.requireGroupeAccess(request.getGroupeId());

        String username = normalizeUsername(request.getUsername());
        ensureUsernameFree(username, null);

        Member member = Member.builder()
                .nom(request.getNom())
                .prenom(request.getPrenom())
                .sexe(request.getSexe())
                .statut(request.getStatut())
                .telephone(request.getTelephone())
                .email(request.getEmail())
                .adresse(request.getAdresse())
                .photoUrl(request.getPhotoUrl())
                .groupeId(request.getGroupeId())
                .username(username)
                .dateAjout(request.getDateAjout() != null ? request.getDateAjout() : java.time.LocalDate.now())
                .build();
        return toDto(memberRepository.save(member));
    }

    @Transactional
    public MemberDto updateMember(Long id, UpdateMemberRequest request) {
        securityHelper.requireRole(UserRole.PRESIDENT);
        Member member = findOrThrow(id);
        securityHelper.requireGroupeAccess(member.getGroupeId());

        member.setNom(request.getNom());
        member.setPrenom(request.getPrenom());
        member.setSexe(request.getSexe());
        member.setStatut(request.getStatut());
        member.setTelephone(request.getTelephone());
        member.setEmail(request.getEmail());
        member.setAdresse(request.getAdresse());
        member.setPhotoUrl(request.getPhotoUrl());
        return toDto(memberRepository.save(member));
    }

    /**
     * Rattache un compte de connexion à une fiche membre (ou le détache si username est vide).
     * Réservé au PRESIDENT du groupe du membre, ou au LEADER.
     */
    @Transactional
    public MemberDto linkAccount(Long id, String rawUsername) {
        UserRole role = securityHelper.getCurrentRole();
        if (role != UserRole.PRESIDENT && role != UserRole.LEADER) {
            throw new AccessDeniedException("Seuls le président et le leader peuvent rattacher un compte");
        }
        Member member = findOrThrow(id);
        if (role == UserRole.PRESIDENT) {
            securityHelper.requireGroupeAccess(member.getGroupeId());
        }
        String username = normalizeUsername(rawUsername);
        ensureUsernameFree(username, member.getId());
        member.setUsername(username);
        return toDto(memberRepository.save(member));
    }

    @Transactional
    public void deleteMember(Long id) {
        securityHelper.requireRole(UserRole.PRESIDENT);
        Member member = findOrThrow(id);
        securityHelper.requireGroupeAccess(member.getGroupeId());
        memberRepository.deleteById(id);
    }

    // ---- Accès internes (appels de service à service, sans utilisateur connecté) ----

    /** Identifiants des fiches membres rattachées à un compte (0 ou 1 en pratique). */
    public List<Long> findMemberIdsByUsername(String username) {
        return memberRepository.findByUsername(username).stream().map(Member::getId).toList();
    }

    /** Effectifs par groupe, sans contrôle de rôle (réservé à l'API interne). */
    public List<MemberSummaryDto> getMembersSummaryInternal() {
        return memberRepository.findMemberCountByGroupe();
    }

    // ---- Utilitaires ----

    /** Membres visibles par l'utilisateur courant : tous pour le LEADER, sinon ceux de ses groupes. */
    private List<Member> scopedMembers() {
        List<Member> members = securityHelper.isLeader()
                ? memberRepository.findAll(Sort.by("nom", "prenom"))
                : memberRepository.findByGroupeIdIn(securityHelper.getCurrentGroupIds());
        return members.stream()
                .sorted(Comparator.comparing((Member m) -> NameMatcher.normalize(m.getNom()))
                        .thenComparing(m -> NameMatcher.normalize(m.getPrenom())))
                .toList();
    }

    private Member findOrThrow(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Membre introuvable : " + id));
    }

    private static String normalizeUsername(String username) {
        return username == null || username.isBlank() ? null : username.trim();
    }

    private void ensureUsernameFree(String username, Long currentMemberId) {
        if (username == null) {
            return;
        }
        memberRepository.findByUsername(username)
                .filter(other -> !other.getId().equals(currentMemberId))
                .ifPresent(other -> {
                    throw new IllegalStateException("Le compte « " + username + " » est déjà rattaché au membre "
                            + other.getNom() + " " + other.getPrenom() + ".");
                });
    }

    private MemberDto toDto(Member member) {
        return MemberDto.builder()
                .id(member.getId())
                .nom(member.getNom())
                .prenom(member.getPrenom())
                .sexe(member.getSexe())
                .statut(member.getStatut())
                .telephone(member.getTelephone())
                .email(member.getEmail())
                .adresse(member.getAdresse())
                .photoUrl(member.getPhotoUrl())
                .groupeId(member.getGroupeId())
                .dateAjout(member.getDateAjout())
                .username(member.getUsername())
                .build();
    }
}
