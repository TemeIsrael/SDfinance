package com.example.member.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Entrée légère de l'annuaire des membres : sert à retrouver quelqu'un par son nom
 * (ex. : le trésorier qui enregistre un paiement) sans exposer toute la fiche.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnnuaireEntryDto {
    private Long id;
    private String nom;
    private String prenom;
    private Long groupeId;
    /** Compte de connexion rattaché, s'il existe */
    private String username;
}
