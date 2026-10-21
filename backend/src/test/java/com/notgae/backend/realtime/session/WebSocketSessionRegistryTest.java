package com.notgae.backend.realtime.session;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.*;

class WebSocketSessionRegistryTest {

    @Test
    void closeAllForMember_closesEveryConnection()
            throws Exception {

        WebSocketSessionRegistry registry =
                new WebSocketSessionRegistry();

        UUID memberId = UUID.randomUUID();

        CustomOAuth2User user = new CustomOAuth2User(
                memberId,
                Map.of("sub", "test"),
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        var authentication =
                new UsernamePasswordAuthenticationToken(
                        user,
                        "N/A",
                        user.getAuthorities()
                );

        WebSocketSession sessionA =
                mock(WebSocketSession.class);
        WebSocketSession sessionB =
                mock(WebSocketSession.class);

        when(sessionA.getId()).thenReturn("session-A");
        when(sessionB.getId()).thenReturn("session-B");

        when(sessionA.getPrincipal()).thenReturn(authentication);
        when(sessionB.getPrincipal()).thenReturn(authentication);

        when(sessionA.isOpen()).thenReturn(true);
        when(sessionB.isOpen()).thenReturn(true);

        registry.register(sessionA);
        registry.register(sessionB);

        registry.closeAllForMember(memberId);

        verify(sessionA).close(CloseStatus.POLICY_VIOLATION);
        verify(sessionB).close(CloseStatus.POLICY_VIOLATION);

        registry.unregister(sessionA);
        registry.unregister(sessionB);
    }
}
