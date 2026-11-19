package com.notgae.backend.realtime.security;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.realtime.session.HttpSessionWebSocketState;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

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
                        times(8))
                .verifyMembership(memberId, 3L);
    }

    @Test
    void connectRejectsUntrustedPrincipalEvenWithForgedNativeHeaders() {

        List<java.security.Principal> invalidPrincipals =
                new java.util.ArrayList<>();

        // HTTP 세션에 인증 주체가 없는 경우
        invalidPrincipals.add(null);

        // 익명 인증 주체
        invalidPrincipals.add(
                new AnonymousAuthenticationToken(
                        "qa2-key",
                        "anonymous",
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_ANONYMOUS"
                                )
                        )
                )
        );

        // 인증되지 않은 주체
        invalidPrincipals.add(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        "forged-user",
                        "N/A"
                )
        );

        // 인증 상태이지만 프로젝트의 OAuth2 주체가 아닌 경우
        invalidPrincipals.add(
                UsernamePasswordAuthenticationToken.authenticated(
                        "forged-user",
                        "N/A",
                        List.of(
                                new SimpleGrantedAuthority("ROLE_USER")
                        )
                )
        );

        for (StompCommand command : List.of(
                StompCommand.CONNECT,
                StompCommand.STOMP
        )) {
            for (java.security.Principal principal
                    : invalidPrincipals) {

                StompHeaderAccessor accessor =
                        StompHeaderAccessor.create(command);

                accessor.setSessionAttributes(
                        Map.of(
                                HttpSessionWebSocketState.ATTRIBUTE,
                                HttpSessionWebSocketState.getOrCreate(
                                        new MockHttpSession()
                                )
                        )
                );

                if (principal != null) {
                    accessor.setUser(principal);
                }

                // 클라이언트가 STOMP 인증 정보를 위조한다.
                accessor.setNativeHeader(
                        "login",
                        "victim-user"
                );

                accessor.setNativeHeader(
                        "passcode",
                        "forged-password"
                );

                accessor.setNativeHeader(
                        "Authorization",
                        "Bearer forged-token"
                );

                Message<byte[]> frame =
                        MessageBuilder.createMessage(
                                new byte[0],
                                accessor.getMessageHeaders()
                        );

                // 클라이언트 헤더로 서버 인증 검사를
                // 우회할 수 없어야 한다.
                assertThatThrownBy(() ->
                        guard.preSend(frame, null)
                )
                        .as(
                                "command=%s, principal=%s",
                                command,
                                principal
                        )
                        .isInstanceOf(
                                AccessDeniedException.class
                        );
            }
        }

        // 인증 실패 시 방 멤버십 조회까지 진행되지 않는다.
        verifyNoInteractions(authorizationService);
    }

    @Test
    void authenticatedMemberCannotImpersonateAnotherMemberUsingNativeHeaders() {

        UUID forgedMemberId = UUID.randomUUID();

        // 실제 로그인 회원은 해당 방에 속하지 않은 상황
        doThrow(new AccessDeniedException("not joined"))
                .when(authorizationService)
                .verifyMembership(memberId, 3L);

        var oauthUser = new CustomOAuth2User(
                memberId,
                Map.of("sub", "real-user"),
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        var authentication =
                new UsernamePasswordAuthenticationToken(
                        oauthUser,
                        "N/A",
                        oauthUser.getAuthorities()
                );

        for (StompCommand command : List.of(
                StompCommand.SUBSCRIBE,
                StompCommand.SEND
        )) {

            var accessor = StompHeaderAccessor.create(command);

            accessor.setDestination(
                    command == StompCommand.SUBSCRIBE
                            ? "/topic/rooms/3/chat"
                            : "/app/rooms/3/chat.send"
            );

            accessor.setUser(authentication);

            accessor.setSessionAttributes(
                    Map.of(
                            HttpSessionWebSocketState.ATTRIBUTE,
                            HttpSessionWebSocketState.getOrCreate(
                                    new MockHttpSession()
                            )
                    )
            );

            // 클라이언트가 다른 회원의 식별자를 전달
            accessor.setNativeHeader(
                    "memberId",
                    forgedMemberId.toString()
            );
            accessor.setNativeHeader(
                    "user-id",
                    forgedMemberId.toString()
            );
            accessor.setNativeHeader(
                    "login",
                    forgedMemberId.toString()
            );

            Message<byte[]> frame =
                    MessageBuilder.createMessage(
                            new byte[0],
                            accessor.getMessageHeaders()
                    );

            // 실제 로그인한 회원 A의 멤버십으로 검증해야 함
            assertThatThrownBy(() -> guard.preSend(frame, null))
                    .isInstanceOf(AccessDeniedException.class);
        }

        // 서버 인증 주체인 memberId로 두 번 검증
        org.mockito.Mockito.verify(
                authorizationService,
                times(2)
        ).verifyMembership(memberId, 3L);

        // 위조한 회원 ID로는 권한 검증하지 않음
        org.mockito.Mockito.verify(
                authorizationService,
                org.mockito.Mockito.never()
        ).verifyMembership(
                org.mockito.ArgumentMatchers.eq(forgedMemberId),
                org.mockito.ArgumentMatchers.anyLong()
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // 서버가 발행하는 토픽으로 직접 전송
            "/topic/rooms/3/chat",
            "/topic/rooms/3/auto-playback",

            // 허용하지 않는 app 명령
            "/app/rooms/3/chat",
            "/app/rooms/3/playback",

            // 방 ID 변형
            "/app/rooms/03/chat.send",
            "/app/rooms/0/chat.send",
            "/app/rooms/-1/chat.send",
            "/app/rooms/*/chat.send",

            // 경로 및 쿼리 변형
            "/app/rooms/3/chat.send/",
            "/app/rooms/3/chat.send/extra",
            "/app/rooms/3/chat.send?roomId=3",
            "/app/rooms/3/chat.send/../chat.send",

            // Long 범위 초과
            "/app/rooms/9223372036854775808/chat.send"
    })
    void sendRejectsMalformedOrUnauthorizedDestinations(
            String destination
    ) {

        var frame = message(StompCommand.SEND, destination);

        assertThatThrownBy(() -> guard.preSend(frame, null))
                .as("Rejected SEND destination: %s", destination)
                .isInstanceOf(AccessDeniedException.class);

        // 허용 목록에 없는 목적지라면
        // DB 기반 멤버십 검증까지 진행하면 안 된다.
        verifyNoInteractions(authorizationService);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            // app 목적지는 구독할 수 없음
            "/app/rooms/3/chat.send",

            // 허용 목록에 없는 토픽
            "/topic/rooms/3/private",

            // 방 ID 변형
            "/topic/rooms/03/chat",
            "/topic/rooms/*/chat",

            // 경로 및 쿼리 변형
            "/topic/rooms/3/chat/",
            "/topic/rooms/3/chat?sub=1",
            "/topic/rooms/3/chat/../members",

            // 다른 메시지 브로커 목적지
            "/user/queue/reply",
            "/queue/rooms/3/chat",

            // Long 범위 초과
            "/topic/rooms/9223372036854775808/chat"
    })
    void subscribeRejectsMalformedOrUnauthorizedDestinations(
            String destination
    ) {

        var frame = message(StompCommand.SUBSCRIBE, destination);

        assertThatThrownBy(() -> guard.preSend(frame, null))
                .as("Rejected SUBSCRIBE destination: %s", destination)
                .isInstanceOf(AccessDeniedException.class);

        // 잘못된 목적지로는 멤버십 검증도 진행하지 않음
        verifyNoInteractions(authorizationService);
    }

    @Test
    void validChatSendRequiresActualRoomMembership() {

        var frame = message(
                StompCommand.SEND,
                "/app/rooms/3/chat.send"
        );

        // 정상 목적지는 인가 검사 후 허용
        assertThatCode(() -> guard.preSend(frame, null))
                .doesNotThrowAnyException();

        // 실제 인증 회원과 목적지의 방 ID로 검증
        verify(authorizationService)
                .verifyMembership(memberId, 3L);
    }

    @Test
    void queuedSubscribeRejectedWhenMembershipRevokedBeforeExecution() {

        var frame = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/3/chat"
        );

        // 1. 회원이 가입된 상태에서 최초 검사 통과
        assertThatCode(() -> guard.preSend(frame, null))
                .doesNotThrowAnyException();

        // 2. 비동기 처리 대기 중 멤버십이 철회됨
        doThrow(new AccessDeniedException("membership revoked"))
                .when(authorizationService)
                .verifyMembership(memberId, 3L);

        // 3. 실제 실행 직전 재검사에서 거부되어야 함
        assertThatThrownBy(
                () -> guard.beforeHandle(frame, null, null)
        ).isInstanceOf(AccessDeniedException.class);

        verify(authorizationService, times(2))
                .verifyMembership(memberId, 3L);
    }

    @Test
    void queuedSubscribeAllowedWhenMembershipRemainsActive() {

        var frame = message(
                StompCommand.SUBSCRIBE,
                "/topic/rooms/3/chat"
        );

        // 1. 최초 검사 통과
        assertThatCode(() -> guard.preSend(frame, null))
                .doesNotThrowAnyException();

        // 2. 실제 실행 시점에도 권한 유지
        assertThatCode(
                () -> guard.beforeHandle(frame, null, null)
        ).doesNotThrowAnyException();

        // 최초 검사 + 실제 실행 직전 검사
        verify(authorizationService, times(2))
                .verifyMembership(memberId, 3L);
    }
}
