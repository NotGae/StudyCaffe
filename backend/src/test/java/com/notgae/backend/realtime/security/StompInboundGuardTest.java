
package com.notgae.backend.realtime.security;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class StompInboundGuardTest {

    private static final UUID MEMBER_ID =
            UUID.fromString(
                    "11111111-2222-3333-4444-555555555555"
            );

    private StudyRoomAuthorizationService authorizationService;
    private StompInboundGuard guard;
    private MessageChannel channel;

    @BeforeEach
    void setUp() {
        authorizationService =
                mock(StudyRoomAuthorizationService.class);

        guard = new StompInboundGuard(authorizationService);
        channel = mock(MessageChannel.class);
    }

    private Authentication signedIn() {

        CustomOAuth2User principal = new CustomOAuth2User(
                MEMBER_ID,
                Map.of("sub", "test-user"),
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        return new UsernamePasswordAuthenticationToken(
                principal,
                "N/A",
                principal.getAuthorities()
        );
    }

    private Message<byte[]> message(
            StompCommand command,
            String destination,
            Authentication auth
    ) {
        StompHeaderAccessor accessor =
                StompHeaderAccessor.create(command);

        if (destination != null) {
            accessor.setDestination(destination);
        }

        accessor.setUser(auth);

        return MessageBuilder.createMessage(
                new byte[0],
                accessor.getMessageHeaders()
        );
    }

    @Test
    void authenticatedConnect_allowed() {

        Message<?> connect = message(
                StompCommand.CONNECT, null, signedIn()
        );

        assertThat(guard.preSend(connect, channel))
                .isSameAs(connect);
    }

    @Test
    void anonymousConnect_denied() {

        Message<?> connect = message(
                StompCommand.CONNECT, null, null
        );

        assertThatThrownBy(
                () -> guard.preSend(connect, channel)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void subscribe_ownRoom_allowed() {

        Message<?> subscribe = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/3/chat",
                signedIn()
        );

        assertThat(guard.preSend(subscribe, channel))
                .isSameAs(subscribe);

        verify(authorizationService)
                .verifyMembership(MEMBER_ID, 3L);
    }

    @Test
    void subscribe_otherRoom_denied() {

        doThrow(new AccessDeniedException("not a member"))
                .when(authorizationService)
                .verifyMembership(MEMBER_ID, 99L);

        Message<?> subscribe = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/99/chat",
                signedIn()
        );

        assertThatThrownBy(
                () -> guard.preSend(subscribe, channel)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void subscribe_invalidDestination_denied() {

        String[] invalidDestinations = {
                "/topic",
                "/topic/rooms",
                "/topic/rooms/3",
                "/topic/rooms/3/unknown",
                "/topic/rooms/3/chat/extra",
                "/topic/rooms/3/presence/extra",
                "/topic/rooms/0/chat",
                "/topic/rooms/0/presence",
                "/topic/rooms/-1/chat",
                "/topic/rooms/abc/presence",
                "/topic/rooms/999999999999999999999/chat",
                "/topic/rooms/3/study-status/extra",
                "/topic/rooms/0/study-status",
                "/topic/rooms/abc/study-status"
        };

        for (String destination : invalidDestinations) {

            Message<?> subscribe = message(
                    StompCommand.SUBSCRIBE,
                    destination,
                    signedIn()
            );

            assertThatThrownBy(
                    () -> guard.preSend(subscribe, channel)
            )
                    .as("destination: %s", destination)
                    .isInstanceOf(AccessDeniedException.class);
        }

        verifyNoInteractions(authorizationService);
    }

    @Test
    void subscribe_withoutLogin_denied() {

        Message<?> subscribe = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/3/chat",
                null
        );

        assertThatThrownBy(
                () -> guard.preSend(subscribe, channel)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(authorizationService);
    }


    @Test
    void send_ownRoom_allowed() {
        Message<?> send = message(
                StompCommand.SEND,
                "/app/rooms/3/chat.send",
                signedIn()
        );

        assertThat(guard.preSend(send, channel))
                .isSameAs(send);

        verify(authorizationService)
                .verifyMembership(MEMBER_ID, 3L);
    }

    @Test
    void send_otherRoom_denied() {
        doThrow(new AccessDeniedException("not a member"))
                .when(authorizationService)
                .verifyMembership(MEMBER_ID, 99L);

        Message<?> send = message(
                StompCommand.SEND,
                "/app/rooms/99/chat.send",
                signedIn()
        );

        assertThatThrownBy(
                () -> guard.preSend(send, channel)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void send_toBrokerDirectly_denied() {
        Message<?> send = message(
                StompCommand.SEND,
                "/topic/rooms/3/chat",
                signedIn()
        );

        assertThatThrownBy(
                () -> guard.preSend(send, channel)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(authorizationService);
    }

    @Test
    void subscribe_ownRoomPresence_allowed() {

        Message<?> subscribe = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/3/presence",
                signedIn()
        );

        assertThat(guard.preSend(subscribe, channel))
                .isSameAs(subscribe);

        verify(authorizationService)
                .verifyMembership(MEMBER_ID, 3L);
    }

    @Test
    void subscribe_otherRoomPresence_denied() {

        doThrow(new AccessDeniedException("not a member"))
                .when(authorizationService)
                .verifyMembership(MEMBER_ID, 99L);

        Message<?> subscribe = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/99/presence",
                signedIn()
        );

        assertThatThrownBy(
                () -> guard.preSend(subscribe, channel)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void send_presenceTopic_denied() {

        Message<?> send = message(
                StompCommand.SEND,
                "/topic/rooms/3/presence",
                signedIn()
        );

        assertThatThrownBy(
                () -> guard.preSend(send, channel)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void subscribe_ownRoomStudyStatus_allowed() {

        Message<?> subscribe = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/3/study-status",
                signedIn()
        );

        assertThat(guard.preSend(subscribe, channel))
                .isSameAs(subscribe);

        verify(authorizationService)
                .verifyMembership(MEMBER_ID, 3L);
    }

    @Test
    void subscribe_otherRoomStudyStatus_denied() {

        doThrow(new AccessDeniedException("not a member"))
                .when(authorizationService)
                .verifyMembership(MEMBER_ID, 99L);

        Message<?> subscribe = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/99/study-status",
                signedIn()
        );

        assertThatThrownBy(() ->
                guard.preSend(subscribe, channel)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void send_directStudyStatus_denied() {

        Message<?> send = message(
                StompCommand.SEND,
                "/topic/rooms/3/study-status",
                signedIn()
        );

        assertThatThrownBy(() ->
                guard.preSend(send, channel)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(authorizationService);
    }
}
