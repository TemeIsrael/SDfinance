package com.example.messaging.model;

import jakarta.persistence.*;
import lombok.*;
import java.util.*;

@Entity
@Table(name = "discussions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Discussion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // User who owns/starts the discussion
    private String ownerUsername;

    // The interlocutor's username – displayed as the conversation name
    private String counterpartUsername;

    // Flag indicating the global discussion (unique).
    // Volontairement sans valeur par défaut : true = discussion globale, null = discussion normale.
    // Avec la contrainte unique, une valeur "false" par défaut interdirait d'avoir plus d'une
    // discussion normale (MySQL autorise plusieurs NULL dans une colonne unique, pas plusieurs false).
    @Column(name = "is_global", unique = true)
    private Boolean isGlobal;

    // Preview of the latest message, updated on each new Message
    private String lastMessagePreview;

    // @Builder.Default : sans cela, Discussion.builder() laisse la liste à null
    // (NullPointerException sur getMessages().size() juste après la création)
    @OneToMany(mappedBy = "discussion", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Message> messages = new ArrayList<>();
}
