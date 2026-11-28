package com.example.member.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "members", indexes = {
        @Index(name = "idx_member_groupe", columnList = "groupe_id")
})
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String prenom;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Sexe sexe;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutMembre statut;

    private String telephone;
    private String email;
    private String adresse;

    /** Photo encodée en data-URL base64 (dépasse largement 255 caractères, d'où MEDIUMTEXT). */
    @Column(name = "photo_url", columnDefinition = "MEDIUMTEXT")
    private String photoUrl;

    /**
     * Compte de connexion (username de l'auth-service) rattaché à cette fiche membre.
     * C'est ce lien — et non plus la comparaison des noms — qui permet à un MEMBRE
     * de retrouver ses propres paiements. Facultatif : tous les membres n'ont pas de compte.
     */
    @Column(name = "username", unique = true)
    private String username;

    /** Date d'ajout du membre (saisie manuelle ou auto) */
    @Column(name = "date_ajout")
    private LocalDate dateAjout;

    /** Clé étrangère vers le groupe : filtrage RBAC */
    @Column(name = "groupe_id")
    private Long groupeId;
}
