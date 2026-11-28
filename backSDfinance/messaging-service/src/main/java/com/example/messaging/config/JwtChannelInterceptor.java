package com.example.messaging.config;

import com.example.common.util.JwtUtil;
import com.example.messaging.repository.DiscussionRepository;
import com.example.messaging.service.DiscussionService;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sécurité du canal STOMP :
 * - CONNECT : authentifie l'utilisateur à partir du jeton JWT ;
 * - SUBSCRIBE : n'autorise l'écoute d'une conversation qu'à ses participants
 *   (la discussion générale reste ouverte à tous les utilisateurs connectés).
 */
@Component
public class JwtChannelInterceptor implements ChannelInterceptor {

    private static final Pattern DISCUSSION_TOPIC = Pattern.compile("^/topic/discussion/(\\d+)$");

    private final JwtUtil jwtUtil;
    private final DiscussionRepository discussionRepository;

    public JwtChannelInterceptor(JwtUtil jwtUtil, DiscussionRepository discussionRepository) {
        this.jwtUtil = jwtUtil;
        this.discussionRepository = discussionRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticate(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            checkSubscription(accessor);
        }
        return message;
    }

    private void authenticate(StompHeaderAccessor accessor) {
        String bearerToken = accessor.getFirstNativeHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            String token = bearerToken.substring(7);
            if (jwtUtil.validateToken(token)) {
                String username = jwtUtil.getUsernameFromToken(token);
                String role = jwtUtil.getRoleFromToken(token);
                accessor.setUser(new UsernamePasswordAuthenticationToken(
                        username, null, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
            }
        }
    }

    private void checkSubscription(StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null) {
            return;
        }
        Matcher m = DISCUSSION_TOPIC.matcher(destination);
        if (!m.matches()) {
            return;
        }
        Principal user = accessor.getUser();
        if (user == null) {
            throw new MessageDeliveryException("Connexion non authentifiée.");
        }
        boolean allowed = discussionRepository.findById(Long.parseLong(m.group(1)))
                .map(d -> DiscussionService.canAccess(d, user.getName()))
                .orElse(false);
        if (!allowed) {
            throw new MessageDeliveryException("Abonnement refusé : cette conversation ne vous concerne pas.");
        }
    }
}
