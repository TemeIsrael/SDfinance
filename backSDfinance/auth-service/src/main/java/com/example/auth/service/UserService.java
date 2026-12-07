package com.example.auth.service;

import com.example.auth.dto.AccountDto;
import com.example.auth.model.User;
import com.example.auth.repository.UserRepository;
import com.example.common.exception.NotFoundException;
import com.example.common.model.UserRole;
import com.example.common.security.SecurityContextHelper;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserService implements UserDetailsService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContextHelper securityHelper;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       SecurityContextHelper securityHelper) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityHelper = securityHelper;
    }

    @Transactional
    public User register(String username, String rawPassword, UserRole role, List<Long> groupeIds,
                         String photoUrl, String email) {
        if (username == null || username.isBlank() || rawPassword == null || rawPassword.isBlank() || role == null) {
            throw new IllegalArgumentException("Nom d'utilisateur, mot de passe et rôle sont obligatoires.");
        }
        if (userRepository.findByUsername(username).isPresent()) {
            throw new IllegalStateException("Ce nom d'utilisateur existe déjà.");
        }
        User user = User.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .role(role)
                .enabled(true)
                .groupeIds(groupeIds != null ? groupeIds : new ArrayList<>())
                .photoUrl(photoUrl)
                .email(email == null || email.isBlank() ? null : email.trim())
                .build();
        return userRepository.save(user);
    }

    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("Utilisateur introuvable : " + username));
    }

    /**
     * Comptes appartenant à un groupe : permet au PRESIDENT de lier une fiche membre à un compte
     * de connexion. Le PRESIDENT ne voit que ses propres groupes, le LEADER voit tout.
     */
    public List<AccountDto> listAccountsOfGroupe(Long groupeId) {
        if (groupeId == null) {
            throw new IllegalArgumentException("Le paramètre groupeId est obligatoire.");
        }
        if (!securityHelper.isLeader()) {
            securityHelper.requireGroupeAccess(groupeId);
        }
        return userRepository.findByGroupeId(groupeId).stream().map(UserService::toAccount).toList();
    }

    /** Leaders actifs : destinataires du rapport mensuel (usage interne, de service à service). */
    public List<AccountDto> listActiveLeaders() {
        return userRepository.findByRoleAndEnabledTrue(UserRole.LEADER).stream().map(UserService::toAccount).toList();
    }

    /** Comptes actifs (usage interne) : interlocuteurs possibles de la messagerie. */
    public List<AccountDto> listActiveAccounts() {
        return userRepository.findByEnabledTrueOrderByUsernameAsc().stream()
                .map(u -> AccountDto.builder().username(u.getUsername()).role(u.getRole().name()).build())
                .toList();
    }

    /**
     * Connexion avec le nom d'utilisateur OU l'adresse e-mail.
     * L'e-mail n'est accepté que s'il désigne un seul compte (il n'est pas unique en base).
     */
    @Override
    public UserDetails loadUserByUsername(String identifiant) throws UsernameNotFoundException {
        return findByIdentifiant(identifiant)
                .orElseThrow(() -> new UsernameNotFoundException("Aucun compte pour : " + identifiant));
    }

    /** Compte désigné par son nom d'utilisateur, ou par son e-mail s'il désigne un seul compte. */
    public java.util.Optional<User> findByIdentifiant(String identifiant) {
        String id = identifiant == null ? "" : identifiant.trim();
        if (id.isEmpty()) return java.util.Optional.empty();
        return userRepository.findByUsername(id).or(() -> {
            List<User> parEmail = id.contains("@") ? userRepository.findByEmailIgnoreCase(id) : List.of();
            return parEmail.size() == 1 ? java.util.Optional.of(parEmail.get(0)) : java.util.Optional.empty();
        });
    }

    /** Remplace le mot de passe d'un compte (réinitialisation par lien e-mail). */
    @Transactional
    public void changerMotDePasse(User user, String nouveauMotDePasse) {
        user.setPasswordHash(passwordEncoder.encode(nouveauMotDePasse));
        userRepository.save(user);
    }

    private static AccountDto toAccount(User u) {
        return AccountDto.builder()
                .username(u.getUsername())
                .role(u.getRole().name())
                .email(u.getEmail())
                .groupeIds(List.copyOf(u.getGroupeIds()))
                .build();
    }
}
