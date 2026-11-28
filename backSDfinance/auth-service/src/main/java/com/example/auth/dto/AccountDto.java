package com.example.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Vue publique minimale d'un compte (jamais le mot de passe). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountDto {
    private String username;
    private String role;
    private String email;
    private List<Long> groupeIds;
}
