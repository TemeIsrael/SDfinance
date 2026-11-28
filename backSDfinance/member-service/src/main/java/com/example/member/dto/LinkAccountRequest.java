package com.example.member.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Rattache (ou détache, si {@code username} est vide) un compte de connexion à une fiche membre. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LinkAccountRequest {
    private String username;
}
