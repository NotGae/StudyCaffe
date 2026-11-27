package com.notgae.backend.realtime.listener;

import com.notgae.backend.realtime.event.StudyRoomOwnerConnectionChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomOwnerLookupFailedEvent;

import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry.Transition;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class StudyRoomOwnerStompConnectionListener {

    private final StudyRoomOwnerConnectionRegistry registry;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    /**
     * STOMP CONNECTED 완료 시 호출.
     */
    @EventListener
    public void onConnected(SessionConnectedEvent event) {

        String sessionId = StompHeaderAccessor
                .wrap(event.getMessage())
                .getSessionId();

        UUID memberId = resolveMemberId(event.getUser());

        if (sessionId == null || memberId == null) {
            return;
        }

        registry.connected(sessionId, memberId)
                .ifPresent(this::publishOwnerChange);
    }

    /**
     * STOMP 연결 종료.
     *
     * Spring에서는 동일 세션에 대해 DISCONNECT 이벤트가
     * 여러 번 발생할 수 있으므로 registry가 중복을 무시한다.
     */
    @EventListener
    public void onDisconnected(SessionDisconnectEvent event) {
        registry.disconnected(event.getSessionId())
                .ifPresent(transition ->
                        publishOwnerChange(
                                transition,
                                clock.instant()
                        )
                );
    }

    /**
     * 실제 스터디룸 방장일 때만 내부 이벤트 발행.
     */
    private void publishOwnerChange(Transition transition) {
        publishOwnerChange(transition, null);
    }

    private void publishOwnerChange(
            Transition transition,
            Instant disconnectedAt
    ) {
        UUID memberId = transition.memberId();

        Optional<Long> roomId;

        try {
            roomId = roomMemberRepository.findActiveOwnedRoomId(
                    memberId,
                    StudyRoomStatus.ACTIVE
            );
        } catch (DataAccessException ex) {
            if (!transition.online() && disconnectedAt != null) {
                log.warn(
                        "Owner room lookup failed after disconnect: ownerId={}, generation={}",
                        memberId,
                        transition.generation(),
                        ex
                );

                eventPublisher.publishEvent(
                        new StudyRoomOwnerLookupFailedEvent(
                                memberId,
                                transition.generation(),
                                disconnectedAt
                        )
                );
                return;
            }

            if (transition.online()) {
                // Registry는 이미 ONLINE과 새 generation을 반영했다.
                // 기존 오프라인 유예/복구 작업은 stale generation 검사로 차단되므로
                // CONNECTED 이벤트 전파를 중단하지 않고 경고만 남긴다.
                log.warn(
                        "Owner room lookup failed after connect: memberId={}, generation={}",
                        memberId,
                        transition.generation(),
                        ex
                );
                return;
            }

            throw ex;
        }

        if (roomId.isEmpty()) {
            return;
        }

        if (!registry.isCurrent(transition)) {
            return;
        }

        eventPublisher.publishEvent(
                new StudyRoomOwnerConnectionChangedEvent(
                        roomId.get(),
                        memberId,
                        transition.online(),
                        transition.generation()
                )
        );

        log.debug(
                "Study room owner connection changed: roomId={}, ownerId={}, online={}, generation={}",
                roomId.get(),
                memberId,
                transition.online(),
                transition.generation()
        );
    }

    private UUID resolveMemberId(Principal principal) {

        if (principal == null) {
            return null;
        }

        try {
            return UUID.fromString(principal.getName());
        } catch (IllegalArgumentException ex) {

            log.debug(
                    "Ignoring non-UUID WebSocket principal: {}",
                    principal.getClass().getName()
            );

            return null;
        }
    }
}