package com.example.messaging.controller;

import com.example.common.security.SecurityContextHelper;
import com.example.messaging.dto.CreateDiscussionRequest;
import com.example.messaging.dto.DiscussionDto;
import com.example.messaging.dto.MessageDto;
import com.example.messaging.model.Discussion;
import com.example.messaging.repository.MessageRepository;
import com.example.messaging.service.DiscussionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/messaging")
public class DiscussionController {

    private final DiscussionService discussionService;
    private final MessageRepository messageRepository;
    private final SecurityContextHelper securityHelper;

    public DiscussionController(DiscussionService discussionService,
                                MessageRepository messageRepository,
                                SecurityContextHelper securityHelper) {
        this.discussionService = discussionService;
        this.messageRepository = messageRepository;
        this.securityHelper = securityHelper;
    }

    /** Discussion générale + conversations privées de l'utilisateur connecté. */
    @GetMapping("/discussions")
    public List<DiscussionDto> getDiscussions() {
        String me = securityHelper.getCurrentUsername();
        return discussionService.discussionsOf(me).stream().map(d -> toDto(d, me)).toList();
    }

    /** Historique d'une conversation : uniquement pour ses participants. */
    @GetMapping("/discussions/{id}/messages")
    public List<MessageDto> getMessages(@PathVariable Long id) {
        discussionService.requireAccess(id, securityHelper.getCurrentUsername());
        return messageRepository.findByDiscussionIdOrderBySentAtAsc(id).stream()
                .map(m -> MessageDto.builder()
                        .id(m.getId())
                        .senderUsername(m.getSenderUsername())
                        .content(m.getContent())
                        .sentAt(m.getSentAt())
                        .build())
                .toList();
    }

    /**
     * Sans interlocuteur : renvoie la discussion générale (comportement historique).
     * Avec {@code counterpartUsername} : ouvre (ou retrouve) la conversation privée avec ce compte.
     */
    @PostMapping("/discussions")
    public ResponseEntity<DiscussionDto> createDiscussion(@RequestBody(required = false) CreateDiscussionRequest request) {
        String me = securityHelper.getCurrentUsername();
        String counterpart = request == null ? null : request.getCounterpartUsername();
        Discussion d = (counterpart == null || counterpart.isBlank())
                ? discussionService.ensureGlobalDiscussion()
                : discussionService.openPrivate(me, counterpart);
        return ResponseEntity.ok(toDto(d, me));
    }

    /** Comptes avec qui ouvrir une conversation privée. */
    @GetMapping("/contacts")
    public List<String> contacts() {
        return discussionService.contacts(securityHelper.getCurrentUsername());
    }

    private DiscussionDto toDto(Discussion d, String me) {
        return DiscussionDto.builder()
                .id(d.getId())
                .ownerUsername(d.getOwnerUsername())
                .counterpartUsername(d.getCounterpartUsername())
                .lastMessagePreview(d.getLastMessagePreview())
                .messageCount((int) messageRepository.countByDiscussionId(d.getId()))
                .global(DiscussionService.isGlobal(d))
                .interlocuteur(DiscussionService.interlocutor(d, me))
                .build();
    }
}
