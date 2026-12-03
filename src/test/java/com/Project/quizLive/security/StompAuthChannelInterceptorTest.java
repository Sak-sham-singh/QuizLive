package com.Project.quizLive.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.Project.quizLive.entity.Role;
import com.Project.quizLive.entity.User;
import com.Project.quizLive.service.SessionAccessService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

class StompAuthChannelInterceptorTest {

    private static final String SECRET = "12345678901234567890123456789012";

    private final JwtService jwtService = new JwtService(SECRET, 60_000);
    private final AppUserDetailsService userDetailsService = mock(AppUserDetailsService.class);
    private final SessionAccessService sessionAccessService = mock(SessionAccessService.class);
    private final MessageChannel channel = mock(MessageChannel.class);
    private StompAuthChannelInterceptor interceptor;

    @BeforeEach
    void setUp() {
        interceptor = new StompAuthChannelInterceptor(jwtService, userDetailsService, sessionAccessService);
        User user = User.builder().id(UUID.randomUUID()).email("s@example.com").password("x").role(Role.STUDENT).build();
        when(userDetailsService.loadUserByUsername("s@example.com")).thenReturn(new AppUserDetails(user));
    }

    @Test
    void connectWithoutTokenShouldBeRejected() {
        assertThatThrownBy(() -> interceptor.preSend(frame(StompCommand.CONNECT, null, null, null), channel))
            .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void connectWithInvalidTokenShouldBeRejected() {
        assertThatThrownBy(() -> interceptor.preSend(frame(StompCommand.CONNECT, "Bearer nope", null, null), channel))
            .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void connectWithValidTokenShouldSetUser() {
        String token = jwtService.generateToken("s@example.com", Role.STUDENT);
        Message<?> result = interceptor.preSend(frame(StompCommand.CONNECT, "Bearer " + token, null, null), channel);
        assertThat(StompHeaderAccessor.wrap(result).getUser().getName()).isEqualTo("s@example.com");
    }

    @Test
    void clientSendShouldBeRejected() {
        String destination = "/topic/sessions/" + UUID.randomUUID() + "/state";
        assertThatThrownBy(() -> interceptor.preSend(frame(StompCommand.SEND, null, destination, user()), channel))
            .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void subscribeShouldRequireSessionAccess() {
        UUID allowed = UUID.randomUUID();
        UUID denied = UUID.randomUUID();
        when(sessionAccessService.canView(any(UUID.class), anyString())).thenReturn(false);
        when(sessionAccessService.canView(allowed, "s@example.com")).thenReturn(true);

        interceptor.preSend(frame(StompCommand.SUBSCRIBE, null, "/topic/sessions/" + allowed + "/questions", user()), channel);
        assertThatThrownBy(() ->
            interceptor.preSend(frame(StompCommand.SUBSCRIBE, null, "/topic/sessions/" + denied + "/questions", user()), channel)
        ).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> interceptor.preSend(frame(StompCommand.SUBSCRIBE, null, "/topic/anything", user()), channel))
            .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() ->
            interceptor.preSend(frame(StompCommand.SUBSCRIBE, null, "/topic/sessions/" + allowed + "/questions", null), channel)
        ).isInstanceOf(AccessDeniedException.class);
    }

    private static UsernamePasswordAuthenticationToken user() {
        return new UsernamePasswordAuthenticationToken("s@example.com", null, java.util.List.of());
    }

    private static Message<byte[]> frame(StompCommand command, String authHeader, String destination, UsernamePasswordAuthenticationToken user) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        if (authHeader != null) {
            accessor.addNativeHeader("Authorization", authHeader);
        }
        if (destination != null) {
            accessor.setDestination(destination);
        }
        if (user != null) {
            accessor.setUser(user);
        }
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
