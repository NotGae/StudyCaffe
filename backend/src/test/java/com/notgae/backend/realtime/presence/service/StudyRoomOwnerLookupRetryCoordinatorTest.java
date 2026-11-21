
package com.notgae.backend.realtime.presence.service;

import com.notgae.backend.realtime.event.StudyRoomOwnerLookupFailedEvent;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.service.StudyRoomOwnerOfflineTxService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.scheduling.TaskScheduler;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ScheduledFuture;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomOwnerLookupRetryCoordinatorTest {

    private static final Long ROOM_ID = 3L;
    private static final UUID OWNER_ID = UUID.fromString(
            "11111111-2222-3333-4444-555555555555"
    );
    private static final Instant NOW =
            Instant.parse("2026-11-21T03:00:00Z");

    @Mock TaskScheduler scheduler;
    @Mock StudyRoomMemberRepository roomMemberRepository;
    @Mock StudyRoomOwnerOfflineTxService txService;

    private StudyRoomOwnerConnectionRegistry registry;
    private StudyRoomOwnerLookupRetryCoordinator coordinator;

    private final List<Runnable> tasks = new ArrayList<>();
    private final List<Instant> scheduledAt = new ArrayList<>();

    @BeforeEach
    void setUp() {
        registry = new StudyRoomOwnerConnectionRegistry();
        coordinator = new StudyRoomOwnerLookupRetryCoordinator(
                registry,
                roomMemberRepository,
                txService,
                scheduler,
                Clock.fixed(NOW, ZoneOffset.UTC),
                30,
                2
        );
    }

    private void stubScheduler() {
        when(scheduler.schedule(
                any(Runnable.class),
                any(Instant.class)
        )).thenAnswer(invocation -> {
            tasks.add(invocation.getArgument(0));
            scheduledAt.add(invocation.getArgument(1));
            return mock(ScheduledFuture.class);
        });
    }

    private StudyRoomOwnerLookupFailedEvent disconnect() {
        registry.connected("tab-1", OWNER_ID);

        var offline = registry.disconnected("tab-1")
                .orElseThrow();

        return new StudyRoomOwnerLookupFailedEvent(
                OWNER_ID,
                offline.generation(),
                NOW
        );
    }

    @Test
    void lookupFailure_schedulesAtOriginalGraceDeadline() {
        stubScheduler();

        coordinator.onLookupFailed(disconnect());

        assertThat(scheduledAt)
                .containsExactly(NOW.plusSeconds(30));
        assertThat(coordinator.hasPending(OWNER_ID)).isTrue();
    }

    @Test
    void recoveredLookup_pausesPlaybackOnlyOnce() {
        stubScheduler();

        var event = disconnect();

        when(roomMemberRepository.findActiveOwnedRoomId(
                OWNER_ID,
                StudyRoomStatus.ACTIVE
        )).thenReturn(Optional.of(ROOM_ID));

        coordinator.onLookupFailed(event);
        coordinator.onLookupFailed(event);

        assertThat(tasks).hasSize(1);

        tasks.getFirst().run();
        tasks.getFirst().run();

        verify(txService, times(1))
                .pauseForOwnerOffline(ROOM_ID, OWNER_ID);

        assertThat(coordinator.hasPending(OWNER_ID)).isFalse();
    }

    @Test
    void databaseStillUnavailable_schedulesRetry() {
        stubScheduler();

        when(roomMemberRepository.findActiveOwnedRoomId(
                OWNER_ID,
                StudyRoomStatus.ACTIVE
        ))
                .thenThrow(new DataAccessResourceFailureException(
                        "DB 장애"
                ))
                .thenReturn(Optional.of(ROOM_ID));

        coordinator.onLookupFailed(disconnect());

        tasks.getFirst().run();

        assertThat(tasks).hasSize(2);

        tasks.get(1).run();

        verify(roomMemberRepository, times(2))
                .findActiveOwnedRoomId(
                        OWNER_ID,
                        StudyRoomStatus.ACTIVE
                );

        verify(txService).pauseForOwnerOffline(
                ROOM_ID,
                OWNER_ID
        );
    }

    @Test
    void ownerReconnects_staleRecoveryDoesNothing() {
        stubScheduler();

        coordinator.onLookupFailed(disconnect());

        registry.connected("tab-2", OWNER_ID);

        tasks.getFirst().run();

        verifyNoInteractions(
                roomMemberRepository,
                txService
        );
    }

    @Test
    void noActiveOwnedRoom_doesNotPausePlayback() {
        stubScheduler();

        when(roomMemberRepository.findActiveOwnedRoomId(
                OWNER_ID,
                StudyRoomStatus.ACTIVE
        )).thenReturn(Optional.empty());

        coordinator.onLookupFailed(disconnect());

        tasks.getFirst().run();

        verifyNoInteractions(txService);
    }
}
