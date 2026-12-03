package com.Project.quizLive.security;

import com.Project.quizLive.service.SessionAccessService;
import io.jsonwebtoken.JwtException;
import java.security.Principal;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

/**
 * Secures STOMP traffic:
 * - CONNECT must carry "Authorization: Bearer <jwt>" as a STOMP header.
 * - SUBSCRIBE is only allowed to /topic/sessions/{id}/... for users who may view that session.
 * - SEND is rejected: clients only listen, all events come from the server.
 */
@Component
@RequiredArgsConstructor
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final Pattern SESSION_TOPIC = Pattern.compile(
        "^/topic/sessions/([0-9a-fA-F-]{36})/(questions|state|leaderboard)$"
    );

    private final JwtService jwtService;
    private final AppUserDetailsService userDetailsService;
    private final SessionAccessService sessionAccessService;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }
        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT) {
            accessor.setUser(authenticate(accessor.getFirstNativeHeader("Authorization")));
        } else if (command == StompCommand.SUBSCRIBE) {
            authorizeSubscription(accessor.getUser(), accessor.getDestination());
        } else if (command == StompCommand.SEND) {
            throw new AccessDeniedException("Clients cannot send messages");
        }
        return message;
    }

    private UsernamePasswordAuthenticationToken authenticate(String authHeader) {
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            throw new BadCredentialsException("Missing bearer token");
        }
        try {
            String username = jwtService.extractSubject(authHeader.substring(BEARER_PREFIX.length()));
            UserDetails user = userDetailsService.loadUserByUsername(username);
            return new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException ex) {
            throw new BadCredentialsException("Invalid token");
        }
    }

    private void authorizeSubscription(Principal user, String destination) {
        if (user == null) {
            throw new AccessDeniedException("Not authenticated");
        }
        Matcher matcher = destination == null ? null : SESSION_TOPIC.matcher(destination);
        if (matcher == null || !matcher.matches()) {
            throw new AccessDeniedException("Unknown destination");
        }
        UUID sessionId;
        try {
            sessionId = UUID.fromString(matcher.group(1));
        } catch (IllegalArgumentException ex) {
            throw new AccessDeniedException("Unknown destination");
        }
        if (!sessionAccessService.canView(sessionId, user.getName())) {
            throw new AccessDeniedException("Not allowed to view this session");
        }
    }
}
