package com.example.Backend.security;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import io.jsonwebtoken.MalformedJwtException;

@ExtendWith(MockitoExtension.class)
class StompAuthChannelInterceptorTest {

    @Mock private JwtService jwtService;
    @Mock private AppUserDetailsService userDetailsService;
    @Mock private MessageChannel channel;

    private StompAuthChannelInterceptor interceptor;

    @BeforeEach
    @SuppressWarnings("unused")
    void initInterceptor() {
        interceptor = new StompAuthChannelInterceptor(jwtService, userDetailsService);
    }

    @Test
    void connect_withValidJwt_setsUser() {
        UserDetails user = User.withUsername("admin").password("x").roles("ADMIN").build();
        when(jwtService.extractUsername("good-token")).thenReturn("admin");
        when(userDetailsService.loadUserByUsername("admin")).thenReturn(user);
        when(jwtService.isTokenValid("good-token", user)).thenReturn(true);

        Message<?> message = connectMessage("Bearer good-token");
        Message<?> result = interceptor.preSend(message, channel);

        assertNotNull(result);
    }

    @Test
    void connect_withoutHeader_throws() {
        Message<?> message = connectMessage(null);
        assertThrows(AccessDeniedException.class, () -> {
            interceptor.preSend(message, channel);
        });
    }

    @Test
    void connect_withInvalidJwt_throws() {
        when(jwtService.extractUsername("bad")).thenThrow(new MalformedJwtException("bad jwt"));
        Message<?> message = connectMessage("Bearer bad");
        assertThrows(AccessDeniedException.class, () -> {
            interceptor.preSend(message, channel);
        });
    }

    private static Message<?> connectMessage(String authorization) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setLeaveMutable(true);
        if (authorization != null) {
            accessor.setNativeHeader("Authorization", authorization);
        }
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
