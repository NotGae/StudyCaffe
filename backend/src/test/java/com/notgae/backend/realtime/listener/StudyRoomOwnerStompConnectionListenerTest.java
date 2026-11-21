package com.notgae.backend.realtime.listener;

import com.notgae.backend.realtime.event.StudyRoomOwnerConnectionChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomOwnerLookupFailedEvent;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;

import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomOwnerStompConnectionListenerTest {

    private static final Long ROOM_ID = 3L;

    private static final UUID OWNER_ID =
            UUID.fromString(
                    "11111111-2222-3333-4444-555555555555"
            );
    private static final Instant NOW =
            Instant.parse("2026-11-21T03:00:00Z");

    @Mock
    StudyRoomMemberRepository roomMemberRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    private StudyRoomOwnerConnectionRegistry registry;
    private StudyRoomOwnerStompConnectionListener listener;

    @BeforeEach
    void setUp() {

        registry = new StudyRoomOwnerConnectionRegistry();

        listener = new StudyRoomOwnerStompConnectionListener(
                registry,
                roomMemberRepository,
                eventPublisher,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    private void stubOwner() {

        when(roomMemberRepository.findActiveOwnedRoomId(
                OWNER_ID,
                StudyRoomStatus.ACTIVE
        )).thenReturn(Optional.of(ROOM_ID));
    }

    private Message<byte[]> message(
            StompCommand command,
            String sessionId
    ) {

        StompHeaderAccessor accessor =
                StompHeaderAccessor.create(command);

        accessor.setSessionId(sessionId);

        return MessageBuilder.createMessage(
                new byte[0],
                accessor.getMessageHeaders()
        );
    }

    private Principal ownerPrincipal() {
        return OWNER_ID::toString;
    }

    private void connect(String sessionId) {

        listener.onConnected(
                new SessionConnectedEvent(
                        this,
                        message(
                                StompCommand.CONNECTED,
                                sessionId
                        ),
                        ownerPrincipal()
                )
        );
    }

    private void disconnect(String sessionId) {

        listener.onDisconnected(
                new SessionDisconnectEvent(
                        this,
                        message(
                                StompCommand.DISCONNECT,
                                sessionId
                        ),
                        sessionId,
                        CloseStatus.NORMAL,
                        ownerPrincipal()
                )
        );
    }

    @Test
    void firstOwnerConnection_publishesOnlineEvent() {

        stubOwner();

        connect("tab-1");

        assertThat(registry.connectionCount(OWNER_ID))
                .isEqualTo(1);

        verify(eventPublisher).publishEvent(
                new StudyRoomOwnerConnectionChangedEvent(
                        ROOM_ID,
                        OWNER_ID,
                        true,
                        1L
                )
        );

        verifyNoMoreInteractions(eventPublisher);
    }

    @Test
    void multipleTabs_publishesOfflineOnlyAfterLastDisconnect() {

        stubOwner();

        connect("tab-1");
        connect("tab-2");

        disconnect("tab-1");

        assertThat(registry.isOnline(OWNER_ID)).isTrue();

        // 현재까지 ONLINE 이벤트 한 번만 발행
        verify(eventPublisher).publishEvent(
                new StudyRoomOwnerConnectionChangedEvent(
                        ROOM_ID,
                        OWNER_ID,
                        true,
                        1L
                )
        );

        disconnect("tab-2");

        assertThat(registry.isOnline(OWNER_ID)).isFalse();

        verify(eventPublisher).publishEvent(
                new StudyRoomOwnerConnectionChangedEvent(
                        ROOM_ID,
                        OWNER_ID,
                        false,
                        2L
                )
        );

        verify(eventPublisher, times(2))
                .publishEvent(any(Object.class));
    }

    @Test
    void duplicateDisconnect_doesNotPublishAgain() {

        stubOwner();

        connect("tab-1");

        disconnect("tab-1");
        disconnect("tab-1");

        verify(eventPublisher, times(2))
                .publishEvent(any(Object.class));

        assertThat(registry.connectionCount(OWNER_ID))
                .isZero();
    }

    @Test
    void reconnect_publishesNewOnlineGeneration() {

        stubOwner();

        connect("tab-1");
        disconnect("tab-1");
        connect("tab-2");

        verify(eventPublisher).publishEvent(
                new StudyRoomOwnerConnectionChangedEvent(
                        ROOM_ID,
                        OWNER_ID,
                        true,
                        3L
                )
        );

        assertThat(registry.isOnline(OWNER_ID)).isTrue();
    }

    @Test
    void normalMember_doesNotPublishOwnerEvent() {

        when(roomMemberRepository.findActiveOwnedRoomId(
                OWNER_ID,
                StudyRoomStatus.ACTIVE
        )).thenReturn(Optional.empty());

        connect("tab-1");
        disconnect("tab-1");

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void unknownDisconnect_isIgnored() {

        disconnect("never-connected");

        verifyNoInteractions(
                roomMemberRepository,
                eventPublisher
        );
    }

    @Test
    void lastDisconnect_dbLookupFailure_requestsRecovery() {
        when(roomMemberRepository.findActiveOwnedRoomId(
                OWNER_ID,
                StudyRoomStatus.ACTIVE
        ))
                .thenReturn(Optional.of(ROOM_ID))
                .thenThrow(
                        new DataAccessResourceFailureException(
                                "일시적인 DB 연결 장애"
                        )
                );

        connect("tab-1");
        disconnect("tab-1");

        assertThat(registry.isOnline(OWNER_ID)).isFalse();

        verify(eventPublisher).publishEvent(
                new StudyRoomOwnerConnectionChangedEvent(
                        ROOM_ID,
                        OWNER_ID,
                        true,
                        1L
                )
        );

        verify(eventPublisher).publishEvent(
                new StudyRoomOwnerLookupFailedEvent(
                        OWNER_ID,
                        2L,
                        NOW
                )
        );

        verify(eventPublisher, times(2))
                .publishEvent(any(Object.class));

        // 중복 DISCONNECT는 새 복구 이벤트를 만들지 않아야 함
        disconnect("tab-1");

        verify(eventPublisher, times(2))
                .publishEvent(any(Object.class));
    }
}