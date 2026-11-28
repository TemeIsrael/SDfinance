package com.example.auth.controller;

import com.example.auth.dto.AccountDto;
import com.example.auth.service.UserService;
import com.example.common.internal.InternalApiGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class AccountController {

    private final UserService userService;
    private final InternalApiGuard internalApiGuard;

    /** Comptes d'un groupe, pour lier une fiche membre à un compte de connexion. */
    @GetMapping("/api/auth/comptes")
    @PreAuthorize("hasAnyAuthority('PRESIDENT', 'LEADER')")
    public List<AccountDto> accountsOfGroupe(@RequestParam Long groupeId) {
        return userService.listAccountsOfGroupe(groupeId).stream()
                .map(a -> AccountDto.builder().username(a.getUsername()).role(a.getRole()).build())
                .toList();
    }

    /** API interne (non exposée par Nginx) : leaders actifs, destinataires du rapport mensuel. */
    @GetMapping("/internal/users/leaders")
    public List<AccountDto> leaders(@RequestHeader(value = InternalApiGuard.HEADER, required = false) String token) {
        internalApiGuard.verify(token);
        return userService.listActiveLeaders();
    }

    /** API interne : comptes actifs, pour choisir un interlocuteur dans la messagerie. */
    @GetMapping("/internal/users")
    public List<AccountDto> activeAccounts(@RequestHeader(value = InternalApiGuard.HEADER, required = false) String token) {
        internalApiGuard.verify(token);
        return userService.listActiveAccounts();
    }
}
