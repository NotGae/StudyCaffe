package com.notgae.backend.realtime.security;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.realtime.session.HttpSessionWebSocketState;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ExecutorChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class StompInboundGuard implements ExecutorChannelInterceptor {

    private static final Pattern ROOM_CHAT_SEND =
            Pattern.compile(
                    "^/app/rooms/([1-9][0-9]*)/chat\\.send$"
            );

    private static final Pattern ROOM_TOPIC = Pattern.compile(
            "^/topic/rooms/([1-9][0-9]*)/(?:chat|presence|study-status|members|playlist|watch-settings|playback|auto-playback)$"
    );

    private final StudyRoomAuthorizationService authorizationService;

    @Override
    public Message<?> preSend(
            Message<?> message,
            MessageChannel channel
    ) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        message,
                        StompHeaderAccessor.class
                );

        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();

        switch (command) {

            case CONNECT, STOMP -> {
                // HTTP 세션에서 전달된 인증 정보 확인
                getAuthenticatedMemberId(accessor);
                return message;
            }

            case SUBSCRIBE -> {
                UUID memberId = getAuthenticatedMemberId(accessor);
                String destination = accessor.getDestination();

                if (destination == null) {
                    throw denied();
                }

                Matcher matcher = ROOM_TOPIC.matcher(destination);
                if (!matcher.matches()) {
                    throw denied();
                }

                Long roomId;
                try {
                    roomId = Long.valueOf(matcher.group(1));
                } catch (NumberFormatException ex) {
                    throw denied();
                }

                authorizationService.verifyMembership(memberId, roomId);
                return message;
            }

            case SEND -> {

                UUID memberId =
                        getAuthenticatedMemberId(accessor);

                String destination = accessor.getDestination();

                if (destination == null) {
                    throw denied();
                }

                Matcher matcher =
                        ROOM_CHAT_SEND.matcher(destination);

                if (!matcher.matches()) {
                    throw denied();
                }

                Long roomId;

                try {
                    roomId = Long.valueOf(matcher.group(1));
                } catch (NumberFormatException ex) {
                    throw denied();
                }

                authorizationService.verifyMembership(
                        memberId,
                        roomId
                );

                return message;
            }

            case UNSUBSCRIBE, DISCONNECT -> {
                return message;
            }

            default -> {
                // ACK, NACK, BEGIN 등
                // 아직 사용하지 않는 명령은 모두 거부
                throw denied();
            }
        }
    }

    private UUID getAuthenticatedMemberId(
            StompHeaderAccessor accessor
    ) {
        requireActiveHttpSession(accessor);
        if (!(accessor.getUser()
                instanceof Authentication authentication)) {
            throw denied();
        }

        if (!authentication.isAuthenticated()
                || authentication
                instanceof AnonymousAuthenticationToken) {
            throw denied();
        }

        if (!(authentication.getPrincipal()
                instanceof CustomOAuth2User oauthUser)) {
            throw denied();
        }

        return oauthUser.getMemberId();
    }

    @Override
    public Message<?> beforeHandle(Message<?> message, MessageChannel channel, MessageHandler handler) {
        var accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor != null && accessor.getCommand() != null) {
            switch (accessor.getCommand()) {
                case CONNECT, STOMP, SEND, SUBSCRIBE -> requireActiveHttpSession(accessor);
                default -> { /* DISCONNECT/UNSUBSCRIBE cleanup remains allowed. */ }
            }
        }
        return message;
    }

    private void requireActiveHttpSession(StompHeaderAccessor accessor) {
        var state = HttpSessionWebSocketState.from(accessor.getSessionAttributes());
        if (state == null) throw denied();
        state.requireActive();
    }

    private AccessDeniedException denied() {
        return new AccessDeniedException(
                "STOMP access denied"
        );
    }
}
