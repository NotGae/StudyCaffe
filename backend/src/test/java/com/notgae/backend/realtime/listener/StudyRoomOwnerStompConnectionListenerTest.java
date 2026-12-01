package com.notgae.backend.realtime.listener;

import com.notgae.backend.realtime.event.StudyRoomOwnerConnectionChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomOwnerLookupFailedEvent;

import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerLookupRetryCoordinator;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerOfflineGraceCoordinator;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.watch.service.StudyRoomOwnerOfflineTxService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.atomic.AtomicInteger;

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

    @Test
    void firstConnect_dbLookupFailure_doesNotPropagateAndKeepsOnlineState() {
        when(roomMemberRepository.findActiveOwnedRoomId(
                OWNER_ID,
                StudyRoomStatus.ACTIVE
        )).thenThrow(new DataAccessResourceFailureException("DB 연결 장애"));

        assertThatCode(() -> connect("tab-1")).doesNotThrowAnyException();

        assertThat(registry.isOnline(OWNER_ID)).isTrue();
        assertThat(registry.connectionCount(OWNER_ID)).isEqualTo(1);
        assertThat(registry.snapshot(OWNER_ID).generation()).isEqualTo(1L);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void multipleTabsDuringDbOutage_queriesOnlyFirstTabAndRecoversOnDisconnect() {
        when(roomMemberRepository.findActiveOwnedRoomId(
                OWNER_ID,
                StudyRoomStatus.ACTIVE
        ))
                .thenThrow(new DataAccessResourceFailureException("DB 일시 장애"))
                .thenReturn(Optional.of(ROOM_ID));

        assertThatCode(() -> {
            connect("tab-1");
            connect("tab-2");
        }).doesNotThrowAnyException();

        assertThat(registry.connectionCount(OWNER_ID)).isEqualTo(2);
        // 두 번째 탭 연결은 이미 ONLINE이므로 추가 DB 조회를 하지 않는다.
        verify(roomMemberRepository, times(1))
                .findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE);

        // 첫 탭 종료는 여전히 ONLINE
        disconnect("tab-1");
        assertThat(registry.isOnline(OWNER_ID)).isTrue();
        verifyNoInteractions(eventPublisher);

        // DB 복구 후 마지막 탭 종료 시 정상적으로 OFFLINE 이벤트 발행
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
    }

    @Test
    void connectDbFailureThenImmediateDisconnectStillFailing_publishesLookupRecovery() {
        when(roomMemberRepository.findActiveOwnedRoomId(
                OWNER_ID,
                StudyRoomStatus.ACTIVE
        )).thenThrow(new DataAccessResourceFailureException("DB 지속 장애"));

        assertThatCode(() -> connect("tab-1")).doesNotThrowAnyException();
        assertThat(registry.isOnline(OWNER_ID)).isTrue();

        assertThatCode(() -> disconnect("tab-1")).doesNotThrowAnyException();
        assertThat(registry.isOnline(OWNER_ID)).isFalse();

        verify(eventPublisher).publishEvent(
                new StudyRoomOwnerLookupFailedEvent(
                        OWNER_ID,
                        2L,
                        NOW
                )
        );
    }

    @Test
    void reconnectWithPendingOfflineGrace_dbLookupFailureStillBlocksStalePause() {
        TaskScheduler scheduler = mock(TaskScheduler.class);
        List<Runnable> scheduledTasks = new ArrayList<>();
        when(scheduler.schedule(any(Runnable.class), any(Instant.class))).thenAnswer(inv -> {
            scheduledTasks.add(inv.getArgument(0));
            return mock(ScheduledFuture.class);
        });
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);

        StudyRoomOwnerOfflineGraceCoordinator graceCoordinator =
                new StudyRoomOwnerOfflineGraceCoordinator(
                        registry, txService, scheduler, Clock.fixed(NOW, ZoneOffset.UTC), 30, 2
                );
        StudyRoomOwnerLookupRetryCoordinator lookupCoordinator =
                new StudyRoomOwnerLookupRetryCoordinator(
                        registry, roomMemberRepository, txService, scheduler, Clock.fixed(NOW, ZoneOffset.UTC), 30, 2
                );

        when(roomMemberRepository.findActiveOwnedRoomId(
                OWNER_ID,
                StudyRoomStatus.ACTIVE
        ))
                .thenReturn(Optional.of(ROOM_ID)) // tab-1 connect
                .thenReturn(Optional.of(ROOM_ID)) // tab-1 disconnect
                .thenThrow(new DataAccessResourceFailureException("재접속 시 DB 장애")); // tab-2 reconnect

        connect("tab-1");
        disconnect("tab-1");

        // 기존 OFFLINE(gen 2) 예약 작업 등록
        var offlineGen2 = new StudyRoomOwnerConnectionChangedEvent(ROOM_ID, OWNER_ID, false, 2L);
        graceCoordinator.onOwnerConnectionChanged(offlineGen2);
        lookupCoordinator.onLookupFailed(new StudyRoomOwnerLookupFailedEvent(OWNER_ID, 2L, NOW));
        assertThat(scheduledTasks).hasSize(2);

        // 재접속 시 DB 조회가 실패하더라도 예외가 전파되지 않고 Registry generation은 3(ONLINE)으로 증가한다.
        assertThatCode(() -> connect("tab-2")).doesNotThrowAnyException();
        assertThat(registry.isOnline(OWNER_ID)).isTrue();
        assertThat(registry.snapshot(OWNER_ID).generation()).isEqualTo(3L);

        // 기존 gen 2 예약 작업들이 뒤늦게 실행돼도 stale generation 검사로 DB 일시정지가 차단된다.
        scheduledTasks.forEach(Runnable::run);
        verifyNoInteractions(txService);
    }

    @Test
    void springEventMulticaster_dbFailureInOwnerListener_doesNotBlockDownstreamConnectedListeners() {
        StudyRoomMemberRepository failingRepo = mock(StudyRoomMemberRepository.class);
        when(failingRepo.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenThrow(new DataAccessResourceFailureException("DB 연결 장애"));

        AtomicInteger downstreamCount = new AtomicInteger();

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.registerBean(StudyRoomOwnerConnectionRegistry.class, StudyRoomOwnerConnectionRegistry::new);
            context.registerBean(StudyRoomMemberRepository.class, () -> failingRepo);
            context.registerBean(Clock.class, () -> Clock.fixed(NOW, ZoneOffset.UTC));
            context.registerBean("aOwnerStompListener", StudyRoomOwnerStompConnectionListener.class);
            context.registerBean("zWebSocketSessionEventListener", WebSocketSessionEventListener.class);
            context.registerBean("zDownstreamConnectedProbe", Object.class, () -> new Object() {
                @EventListener
                public void onConnected(SessionConnectedEvent ignored) {
                    downstreamCount.incrementAndGet();
                }
            });
            context.refresh();

            SessionConnectedEvent event = new SessionConnectedEvent(
                    this,
                    message(StompCommand.CONNECTED, "spring-tab-1"),
                    ownerPrincipal()
            );

            assertThatCode(() -> context.publishEvent(event)).doesNotThrowAnyException();
            assertThat(downstreamCount.get()).isEqualTo(1);
            assertThat(context.getBean(StudyRoomOwnerConnectionRegistry.class).isOnline(OWNER_ID)).isTrue();
        }
    }
}
