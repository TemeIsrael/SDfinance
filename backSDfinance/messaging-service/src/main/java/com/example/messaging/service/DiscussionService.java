package com.example.messaging.service;

import com.example.common.exception.NotFoundException;
import com.example.messaging.client.AuthDirectoryClient;
import com.example.messaging.model.Discussion;
import com.example.messaging.repository.DiscussionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Discussions : une discussion générale ouverte à tous, plus des conversations privées
 * entre deux comptes. Une conversation privée n'est lisible et utilisable que par ses deux participants.
 */
@Service
public class DiscussionService {

    private final DiscussionRepository discussionRepository;
    private final AuthDirectoryClient authDirectory;

    public DiscussionService(DiscussionRepository discussionRepository, AuthDirectoryClient authDirectory) {
        this.discussionRepository = discussionRepository;
        this.authDirectory = authDirectory;
    }

    /**
     * Ensure that a global discussion exists. If it does not, create it.
     * The global discussion has both ownerUsername and counterpartUsername set to "global"
     * and the flag isGlobal = true.
     */
    @Transactional
    public Discussion ensureGlobalDiscussion() {
        return discussionRepository.findByIsGlobalTrue().orElseGet(() -> {
            Discussion d = Discussion.builder()
                    .ownerUsername("global")
                    .counterpartUsername("global")
                    .isGlobal(true)
                    .lastMessagePreview("")
                    .build();
            return discussionRepository.save(d);
        });
    }

    /** La discussion générale en premier, puis les conversations privées de l'utilisateur (A→Z). */
    @Transactional
    public List<Discussion> discussionsOf(String username) {
        List<Discussion> result = new ArrayList<>();
        result.add(ensureGlobalDiscussion());
        discussionRepository.findByOwnerUsernameOrCounterpartUsername(username, username).stream()
                .filter(d -> !isGlobal(d))
                .sorted(Comparator.comparing(d -> interlocutor(d, username).toLowerCase()))
                .forEach(result::add);
        return result;
    }

    /**
     * Ouvre la conversation privée entre l'utilisateur courant et {@code counterpart}
     * (la retrouve si elle existe déjà, dans un sens ou dans l'autre).
     */
    @Transactional
    public Discussion openPrivate(String me, String counterpart) {
        String other = counterpart == null ? "" : counterpart.trim();
        if (other.isEmpty()) {
            throw new IllegalArgumentException("Indiquez avec qui discuter.");
        }
        if (other.equalsIgnoreCase(me)) {
            throw new IllegalArgumentException("Vous ne pouvez pas ouvrir une conversation avec vous-même.");
        }
        return discussionRepository.findPrivateBetween(me, other).orElseGet(() -> {
            String exactName = contacts(me).stream()
                    .filter(u -> u.equalsIgnoreCase(other))
                    .findFirst()
                    .orElseThrow(() -> new NotFoundException("Aucun compte nommé « " + other + " »."));
            return discussionRepository.save(Discussion.builder()
                    .ownerUsername(me)
                    .counterpartUsername(exactName)
                    .lastMessagePreview("")
                    .build());
        });
    }

    /** Comptes avec qui l'utilisateur peut ouvrir une conversation (tous sauf lui-même). */
    public List<String> contacts(String me) {
        try {
            return authDirectory.activeAccounts().stream()
                    .map(AuthDirectoryClient.Account::username)
                    .filter(u -> !u.equalsIgnoreCase(me))
                    .toList();
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "La liste des comptes est momentanément indisponible.");
        }
    }

    /** Retrouve une discussion et vérifie que l'utilisateur y participe. */
    public Discussion requireAccess(Long discussionId, String username) {
        Discussion d = discussionRepository.findById(discussionId)
                .orElseThrow(() -> new NotFoundException("Discussion introuvable : " + discussionId));
        if (!canAccess(d, username)) {
            throw new AccessDeniedException("Cette conversation ne vous concerne pas.");
        }
        return d;
    }

    public static boolean canAccess(Discussion d, String username) {
        return isGlobal(d)
                || (username != null && (username.equals(d.getOwnerUsername()) || username.equals(d.getCounterpartUsername())));
    }

    public static boolean isGlobal(Discussion d) {
        return Boolean.TRUE.equals(d.getIsGlobal());
    }

    /** Nom de l'autre participant (ou « Discussion générale »). */
    public static String interlocutor(Discussion d, String me) {
        if (isGlobal(d)) {
            return "Discussion générale";
        }
        return me != null && me.equals(d.getOwnerUsername()) ? d.getCounterpartUsername() : d.getOwnerUsername();
    }
}
