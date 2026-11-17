package com.notgae.backend.realtime.security;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.realtime.session.HttpSessionWebSocketState;
import org.springframework.mock.web.MockHttpSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class StompInboundGuardTest {

    @Mock StudyRoomAuthorizationService authorizationService;
    @InjectMocks StompInboundGuard guard;

    private final UUID memberId = UUID.randomUUID();

    @Test
    void endedHttpSessionRejectsConnectSubscribeAndSendBeforeMembershipLookup() {
        for (StompCommand command : List.of(StompCommand.CONNECT, StompCommand.STOMP,
                StompCommand.SUBSCRIBE, StompCommand.SEND)) {
            var frame = message(command, command == StompCommand.SEND
                    ? "/app/rooms/3/chat.send" : "/topic/rooms/3/chat");
            var attributes = StompHeaderAccessor.wrap(frame).getSessionAttributes();
            HttpSessionWebSocketState.from(attributes).valueUnbound(null);
            assertThatThrownBy(() -> guard.preSend(frame, null)).isInstanceOf(AccessDeniedException.class);
        }
        verifyNoInteractions(authorizationService);
    }

    @Test
    void queuedSendAndSubscribeAreRecheckedWhenExecutorStartsHandling() {
        for (StompCommand command : List.of(StompCommand.SEND, StompCommand.SUBSCRIBE)) {
            var frame = message(command, command == StompCommand.SEND
                    ? "/app/rooms/3/chat.send" : "/topic/rooms/3/chat");
            guard.preSend(frame, null);
            HttpSessionWebSocketState.from(StompHeaderAccessor.wrap(frame).getSessionAttributes()).valueUnbound(null);
            assertThatThrownBy(() -> guard.beforeHandle(frame, null, null))
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    void missingHttpSessionStateCannotUseCapturedAuthentication() {
        var accessor = StompHeaderAccessor.wrap(message(StompCommand.CONNECT, null));
        accessor.setSessionAttributes(Map.of());
        var frame = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
        assertThatThrownBy(() -> guard.preSend(frame, null)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void endedSessionStillAllowsDisconnectCleanup() {
        var frame = message(StompCommand.DISCONNECT, null);
        HttpSessionWebSocketState.from(StompHeaderAccessor.wrap(frame).getSessionAttributes()).valueUnbound(null);
        assertThatCode(() -> { guard.preSend(frame, null); guard.beforeHandle(frame, null, null); })
                .doesNotThrowAnyException();
    }

    private Message<byte[]> message(StompCommand command, String destination) {
        var user = new CustomOAuth2User(
                memberId,
                Map.of("sub", "test-user"),
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        var auth = new UsernamePasswordAuthenticationToken(
                user, "N/A", user.getAuthorities()
        );
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setDestination(destination);
        accessor.setUser(auth);
        accessor.setSessionAttributes(Map.of(HttpSessionWebSocketState.ATTRIBUTE,
                HttpSessionWebSocketState.getOrCreate(new MockHttpSession())));
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    @Test
    void autoPlaybackTopic_joinedMemberCanSubscribe() {
        var frame = message(StompCommand.SUBSCRIBE, "/topic/rooms/3/auto-playback");
        assertThatCode(() -> guard.preSend(frame, null)).doesNotThrowAnyException();
        verify(authorizationService).verifyMembership(memberId, 3L);
    }

    @Test
    void autoPlaybackTopic_nonMemberCannotSubscribe() {
        doThrow(new AccessDeniedException("not joined"))
                .when(authorizationService).verifyMembership(memberId, 3L);
        assertThatThrownBy(() -> guard.preSend(
                message(StompCommand.SUBSCRIBE, "/topic/rooms/3/auto-playback"), null
        )).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void autoPlaybackTopic_clientCannotSend() {
        assertThatThrownBy(() -> guard.preSend(
                message(StompCommand.SEND, "/topic/rooms/3/auto-playback"), null
        )).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(authorizationService);
    }

    @Test
    void autoPlaybackTopic_invalidDestinationsAreDenied() {
        for (String destination : List.of(
                "/topic/rooms/0/auto-playback", "/topic/rooms/-1/auto-playback",
                "/topic/rooms/3/auto-playback/other", "/topic/rooms/3/auto-playback.send",
                "/topic/rooms/999999999999999999999999999/auto-playback")) {
            assertThatThrownBy(() -> guard.preSend(
                    message(StompCommand.SUBSCRIBE, destination), null
            )).isInstanceOf(AccessDeniedException.class);
        }
        verifyNoInteractions(authorizationService);
    }

    @Test
    void membersTopic_isAllowedForJoinedMember() {
        Message<byte[]> frame = message(
                StompCommand.SUBSCRIBE, "/topic/rooms/3/members"
        );
        assertThatCode(() -> guard.preSend(frame, null))
                .doesNotThrowAnyException();
        verify(authorizationService).verifyMembership(memberId, 3L);
    }

    @Test
    void membersTopic_deniedForNonMember() {
        doThrow(new AccessDeniedException("not a member"))
                .when(authorizationService).verifyMembership(memberId, 3L);
        Message<byte[]> frame = message(
                StompCommand.SUBSCRIBE, "/topic/rooms/3/members"
        );
        assertThatThrownBy(() -> guard.preSend(frame, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void membersTopic_rejectsClientSend() {
        Message<byte[]> frame = message(
                StompCommand.SEND, "/topic/rooms/3/members"
        );
        assertThatThrownBy(() -> guard.preSend(frame, null))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(authorizationService);
    }

    @Test
    void unknownOrMalformedSubscription_isDenied() {
        assertThatThrownBy(() -> guard.preSend(
                message(StompCommand.SUBSCRIBE, "/topic/rooms/0/members"), null
        )).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> guard.preSend(
                message(StompCommand.SUBSCRIBE, "/topic/rooms/3/bans"), null
        )).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(authorizationService);
    }

    @Test
    void playlistTopic_allowedForJoinedMember() {

        var frame = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/3/playlist"
        );

        assertThatCode(
                () -> guard.preSend(frame, null)
        ).doesNotThrowAnyException();

        verify(authorizationService)
                .verifyMembership(memberId, 3L);
    }

    @Test
    void watchSettingsTopic_allowedForJoinedMember() {

        var frame = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/3/watch-settings"
        );

        assertThatCode(
                () -> guard.preSend(frame, null)
        ).doesNotThrowAnyException();

        verify(authorizationService)
                .verifyMembership(memberId, 3L);
    }

    @Test
    void playlistTopic_deniedForNonMember() {

        doThrow(new AccessDeniedException("not joined"))
                .when(authorizationService)
                .verifyMembership(memberId, 3L);

        var frame = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/3/playlist"
        );

        assertThatThrownBy(
                () -> guard.preSend(frame, null)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void clientCannotForgePlaylistOrWatchSettingsEvents() {

        var playlist = message(
                StompCommand.SEND,
                "/topic/rooms/3/playlist"
        );

        var settings = message(
                StompCommand.SEND,
                "/topic/rooms/3/watch-settings"
        );

        assertThatThrownBy(
                () -> guard.preSend(playlist, null)
        ).isInstanceOf(AccessDeniedException.class);

        assertThatThrownBy(
                () -> guard.preSend(settings, null)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(authorizationService);
    }

    @Test
    void playbackTopic_joinedMemberCanSubscribe() {

        var frame = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/3/playback"
        );

        assertThatCode(
                () -> guard.preSend(frame, null)
        ).doesNotThrowAnyException();

        verify(authorizationService)
                .verifyMembership(memberId, 3L);
    }

    @Test
    void playbackTopic_nonMemberCannotSubscribe() {

        doThrow(new AccessDeniedException("not joined"))
                .when(authorizationService)
                .verifyMembership(memberId, 3L);

        var frame = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/3/playback"
        );

        assertThatThrownBy(
                () -> guard.preSend(frame, null)
        ).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void playbackTopic_clientCannotSend() {

        var frame = message(
                StompCommand.SEND,
                "/topic/rooms/3/playback"
        );

        assertThatThrownBy(
                () -> guard.preSend(frame, null)
        ).isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(authorizationService);
    }

    @Test
    void playbackTopic_invalidDestinationIsDenied() {

        for (String destination : List.of(
                "/topic/rooms/0/playback",
                "/topic/rooms/-1/playback",
                "/topic/rooms/3/playback/other",
                "/topic/rooms/3/playback.send"
        )) {
            assertThatThrownBy(
                    () -> guard.preSend(
                            message(
                                    StompCommand.SUBSCRIBE,
                                    destination
                            ),
                            null
                    )
            ).isInstanceOf(AccessDeniedException.class);
        }

        verifyNoInteractions(authorizationService);
    }

    @Test
    void subscribeAllowsAllSupportedRoomTopics() {
        for (String topic : List.of(
                "chat", "presence", "study-status", "members",
                "playlist", "watch-settings", "playback", "auto-playback"
        )) {
            var frame = message(
                    StompCommand.SUBSCRIBE,
                    "/topic/rooms/3/" + topic
            );

            assertThatCode(() -> guard.preSend(frame, null))
                    .doesNotThrowAnyException();
        }

        org.mockito.Mockito.verify(authorizationService,
                        org.mockito.Mockito.times(8))
                .verifyMembership(memberId, 3L);
    }
}
