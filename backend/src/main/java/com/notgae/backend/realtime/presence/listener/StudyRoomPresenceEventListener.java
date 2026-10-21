package com.notgae.backend.realtime.presence.listener;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.realtime.presence.dto.StudyRoomPresenceResponse;
import com.notgae.backend.realtime.presence.service.StudyRoomPresenceRegistry;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;
import org.springframework.web.socket.messaging.SessionUnsubscribeEvent;

import java.security.Principal;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class StudyRoomPresenceEventListener {

    private static final Pattern PRESENCE_TOPIC =
            Pattern.compile(
                    "^/topic/rooms/([1-9][0-9]*)/presence$"
            );

    private final StudyRoomPresenceRegistry registry;
    private final SimpMessagingTemplate messagingTemplate;

    // ========================================
    // SUBSCRIBE
    // ========================================

    @EventListener
    public void onSubscribe(SessionSubscribeEvent event) {

        StompHeaderAccessor accessor =
                StompHeaderAccessor.wrap(event.getMessage());

        String destination = accessor.getDestination();
        String sessionId = accessor.getSessionId();
        String subscriptionId = accessor.getSubscriptionId();

        if (destination == null
                || sessionId == null
                || subscriptionId == null) {
            return;
        }

        Matcher matcher = PRESENCE_TOPIC.matcher(destination);

        // 일반 채팅 구독은 Presence 대상이 아님
        if (!matcher.matches()) {
            return;
        }

        UUID memberId = extractMemberId(event.getUser());

        if (memberId == null) {
            return;
        }

        Long roomId;

        try {
            roomId = Long.valueOf(matcher.group(1));
        } catch (NumberFormatException ex) {
            return;
        }

        StudyRoomPresenceResponse response =
                registry.subscribe(
                        sessionId,
                        subscriptionId,
                        roomId,
                        memberId
                );

        publishIfChanged(response);
    }

    // ========================================
    // UNSUBSCRIBE
    // ========================================

    @EventListener
    public void onUnsubscribe(SessionUnsubscribeEvent event) {

        StompHeaderAccessor accessor =
                StompHeaderAccessor.wrap(event.getMessage());

        String sessionId = accessor.getSessionId();
        String subscriptionId = accessor.getSubscriptionId();

        if (sessionId == null || subscriptionId == null) {
            return;
        }

        StudyRoomPresenceResponse response =
                registry.unsubscribe(
                        sessionId,
                        subscriptionId
                );

        publishIfChanged(response);
    }

    // ========================================
    // DISCONNECT
    // ========================================

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {

        List<StudyRoomPresenceResponse> changed =
                registry.disconnect(event.getSessionId());

        for (StudyRoomPresenceResponse response : changed) {
            publishIfChanged(response);
        }
    }

    private UUID extractMemberId(Principal principal) {

        if (!(principal instanceof Authentication auth)
                || !auth.isAuthenticated()
                || !(auth.getPrincipal()
                instanceof CustomOAuth2User user)) {
            return null;
        }

        return user.getMemberId();
    }

    private void publishIfChanged(
            StudyRoomPresenceResponse response
    ) {
        if (response == null) {
            return;
        }

        String destination =
                "/topic/rooms/" + response.roomId() + "/presence";

        try {
            messagingTemplate.convertAndSend(
                    destination,
                    response
            );

        } catch (RuntimeException ex) {
            log.error(
                    "Presence 브로드캐스트 실패: roomId={}",
                    response.roomId(),
                    ex
            );
        }
    }
}