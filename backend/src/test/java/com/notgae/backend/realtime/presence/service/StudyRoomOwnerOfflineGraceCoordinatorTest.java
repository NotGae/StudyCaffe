package com.notgae.backend.realtime.presence.service;

import com.notgae.backend.realtime.event.StudyRoomOwnerConnectionChangedEvent;
import com.notgae.backend.studyroom.service.StudyRoomOwnerOfflineTxService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.scheduling.TaskScheduler;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ScheduledFuture;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomOwnerOfflineGraceCoordinatorTest {

    private static final Long ROOM_ID = 3L;

    private static final UUID OWNER_ID = UUID.fromString(
            "11111111-2222-3333-4444-555555555555"
    );

    private static final Instant NOW =
            Instant.parse("2026-11-04T09:00:00Z");

    @Mock
    TaskScheduler taskScheduler;

    @Mock
    StudyRoomOwnerOfflineTxService txService;

    private StudyRoomOwnerConnectionRegistry registry;
    private StudyRoomOwnerOfflineGraceCoordinator coordinator;

    private final List<Runnable> tasks = new ArrayList<>();
    private final List<ScheduledFuture<?>> futures = new ArrayList<>();

    @BeforeEach
    void setUp() {

        registry = new StudyRoomOwnerConnectionRegistry();

        coordinator = new StudyRoomOwnerOfflineGraceCoordinator(
                registry,
                txService,
                taskScheduler,
                Clock.fixed(NOW, ZoneOffset.UTC),
                30L,
                2L
        );
    }

    private void stubScheduler() {

        when(taskScheduler.schedule(
                any(Runnable.class),
                any(Instant.class)
        )).thenAnswer(invocation -> {

            Runnable runnable = invocation.getArgument(0);

            ScheduledFuture<?> future =
                    mock(ScheduledFuture.class);

            tasks.add(runnable);
            futures.add(future);

            return future;
        });
    }

    private StudyRoomOwnerConnectionChangedEvent disconnect() {

        registry.connected("tab-1", OWNER_ID);

        var transition = registry.disconnected("tab-1")
                .orElseThrow();

        return new StudyRoomOwnerConnectionChangedEvent(
                ROOM_ID,
                OWNER_ID,
                false,
                transition.generation()
        );
    }

    @Test
    void lastDisconnect_schedules30SecondGrace() {

        stubScheduler();

        coordinator.onOwnerConnectionChanged(disconnect());

        assertThat(coordinator.hasPending(ROOM_ID)).isTrue();

        assertThat(tasks).hasSize(1);

        verify(taskScheduler).schedule(
                any(Runnable.class),
                eq(NOW.plusSeconds(30))
        );

        verifyNoInteractions(txService);
    }

    @Test
    void reconnectWithinGrace_cancelsPending() {

        stubScheduler();

        coordinator.onOwnerConnectionChanged(disconnect());

        var online = registry.connected(
                "tab-2",
                OWNER_ID
        ).orElseThrow();

        coordinator.onOwnerConnectionChanged(
                new StudyRoomOwnerConnectionChangedEvent(
                        ROOM_ID,
                        OWNER_ID,
                        true,
                        online.generation()
                )
        );

        assertThat(coordinator.hasPending(ROOM_ID)).isFalse();

        verify(futures.getFirst()).cancel(false);

        // 취소와 실제 작업 실행이 경쟁하는 경우
        tasks.getFirst().run();

        verifyNoInteractions(txService);
    }

    @Test
    void graceExpired_callsPauseService() {

        stubScheduler();

        coordinator.onOwnerConnectionChanged(disconnect());

        tasks.getFirst().run();

        verify(txService).pauseForOwnerOffline(
                ROOM_ID,
                OWNER_ID
        );

        assertThat(coordinator.hasPending(ROOM_ID)).isFalse();
    }

    @Test
    void duplicateOfflineEvent_doesNotScheduleTwice() {

        stubScheduler();

        var offline = disconnect();

        coordinator.onOwnerConnectionChanged(offline);
        coordinator.onOwnerConnectionChanged(offline);

        assertThat(tasks).hasSize(1);

        verify(taskScheduler, times(1)).schedule(
                any(Runnable.class),
                any(Instant.class)
        );
    }

    @Test
    void staleOfflineEvent_afterReconnect_isIgnored() {

        registry.connected("tab-1", OWNER_ID);

        var offline = registry.disconnected("tab-1")
                .orElseThrow();

        registry.connected("tab-2", OWNER_ID);

        coordinator.onOwnerConnectionChanged(
                new StudyRoomOwnerConnectionChangedEvent(
                        ROOM_ID,
                        OWNER_ID,
                        false,
                        offline.generation()
                )
        );

        assertThat(coordinator.hasPending(ROOM_ID)).isFalse();

        verifyNoInteractions(taskScheduler, txService);
    }

    @Test
    void dbFailure_retriesAfterTwoSeconds() {

        stubScheduler();

        when(txService.pauseForOwnerOffline(
                ROOM_ID,
                OWNER_ID
        ))
                .thenThrow(
                        new IllegalStateException("DB 연결 장애")
                )
                .thenReturn(true);

        coordinator.onOwnerConnectionChanged(disconnect());

        tasks.getFirst().run();

        assertThat(tasks).hasSize(2);

        verify(taskScheduler).schedule(
                any(Runnable.class),
                eq(NOW.plusSeconds(2))
        );

        assertThat(coordinator.hasPending(ROOM_ID)).isTrue();

        // DB 복구 이후 재시도
        tasks.get(1).run();

        verify(txService, times(2))
                .pauseForOwnerOffline(
                        ROOM_ID,
                        OWNER_ID
                );

        assertThat(coordinator.hasPending(ROOM_ID)).isFalse();
    }

    @Test
    void staleOnlineEvent_cannotCancelNewOfflineGeneration() {

        stubScheduler();

        // generation 1: ONLINE
        registry.connected("tab-1", OWNER_ID);

        // generation 2: OFFLINE
        var firstOffline = registry.disconnected("tab-1")
                .orElseThrow();

        coordinator.onOwnerConnectionChanged(
                new StudyRoomOwnerConnectionChangedEvent(
                        ROOM_ID,
                        OWNER_ID,
                        false,
                        firstOffline.generation()
                )
        );

        // generation 3: ONLINE
        var online = registry.connected(
                "tab-2",
                OWNER_ID
        ).orElseThrow();

        // generation 4: OFFLINE
        var secondOffline = registry.disconnected("tab-2")
                .orElseThrow();

        coordinator.onOwnerConnectionChanged(
                new StudyRoomOwnerConnectionChangedEvent(
                        ROOM_ID,
                        OWNER_ID,
                        false,
                        secondOffline.generation()
                )
        );

        // 늦게 들어온 generation 3의 ONLINE 이벤트
        coordinator.onOwnerConnectionChanged(
                new StudyRoomOwnerConnectionChangedEvent(
                        ROOM_ID,
                        OWNER_ID,
                        true,
                        online.generation()
                )
        );

        // generation 4 예약은 그대로 유지
        assertThat(coordinator.hasPending(ROOM_ID)).isTrue();

        // 이전 작업은 실행되지 않아야 함
        tasks.getFirst().run();
        verifyNoInteractions(txService);

        // 최신 generation 4 작업만 실행
        tasks.get(1).run();

        verify(txService, times(1))
                .pauseForOwnerOffline(ROOM_ID, OWNER_ID);
    }

    @Test
    void dbFailure_thenOwnerReconnects_cancelsRetry() {

        stubScheduler();

        when(txService.pauseForOwnerOffline(
                ROOM_ID,
                OWNER_ID
        )).thenThrow(
                new IllegalStateException("일시적인 DB 장애")
        );

        // 방장 마지막 연결 종료
        coordinator.onOwnerConnectionChanged(
                disconnect()
        );

        // 첫 번째 유예 작업 실행 -> DB 실패
        tasks.getFirst().run();

        // 2초 후 재시도 예약 확인
        assertThat(tasks).hasSize(2);
        assertThat(coordinator.hasPending(ROOM_ID))
                .isTrue();

        // 재시도 전 방장 재접속
        var online = registry.connected(
                "tab-2",
                OWNER_ID
        ).orElseThrow();

        coordinator.onOwnerConnectionChanged(
                new StudyRoomOwnerConnectionChangedEvent(
                        ROOM_ID,
                        OWNER_ID,
                        true,
                        online.generation()
                )
        );

        // 기존 재시도 예약 취소
        assertThat(coordinator.hasPending(ROOM_ID))
                .isFalse();

        verify(futures.get(1)).cancel(false);

        // 취소된 Runnable이 뒤늦게 실행되는 경우까지 검증
        tasks.get(1).run();

        // 오프라인 DB 처리는 첫 실패 이후 다시 호출되지 않아야 함
        verify(txService, times(1))
                .pauseForOwnerOffline(
                        ROOM_ID,
                        OWNER_ID
                );
    }
}