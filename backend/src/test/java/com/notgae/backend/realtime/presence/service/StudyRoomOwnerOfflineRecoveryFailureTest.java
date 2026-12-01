package com.notgae.backend.realtime.presence.service;

import com.notgae.backend.realtime.event.StudyRoomOwnerConnectionChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomOwnerLookupFailedEvent;
import com.notgae.backend.realtime.listener.StudyRoomOwnerStompConnectionListener;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.watch.service.StudyRoomOwnerOfflineTxService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.task.TaskRejectedException;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Ponytail Audit #22 deterministic reproduction & recovery verification suite.
 *
 * <p>Path A verifies initial DB lookup failure recovery and concurrency/policy invariants.
 * Path B verifies TaskScheduler.schedule() rejection (exception / null) across both
 * StudyRoomOwnerLookupRetryCoordinator and StudyRoomOwnerOfflineGraceCoordinator,
 * including reconcile rediscovery, reconnect cancellation, and shutdown safety.
 */
@ExtendWith(MockitoExtension.class)
class StudyRoomOwnerOfflineRecoveryFailureTest {

    private static final Long ROOM_ID = 3L;
    private static final Long OTHER_ROOM_ID = 9L;
    private static final UUID OWNER_ID =
            UUID.fromString("11111111-2222-3333-4444-555555555555");
    private static final UUID OTHER_OWNER_ID =
            UUID.fromString("99999999-2222-3333-4444-555555555555");
    private static final Instant NOW =
            Instant.parse("2026-11-25T09:00:00Z");

    @Mock
    TaskScheduler taskScheduler;

    @Mock
    StudyRoomMemberRepository roomMemberRepository;

    @Mock
    StudyRoomOwnerOfflineTxService txService;

    private StudyRoomOwnerConnectionRegistry registry;
    private StudyRoomOwnerLookupRetryCoordinator lookupRetryCoordinator;
    private StudyRoomOwnerOfflineGraceCoordinator graceCoordinator;
    private StudyRoomOwnerStompConnectionListener listener;

    private final List<Runnable> scheduledTasks = new ArrayList<>();
    private final List<Instant> scheduledAt = new ArrayList<>();
    private final List<ScheduledFuture<?>> scheduledFutures = new ArrayList<>();

    @BeforeEach
    void setUp() {
        scheduledTasks.clear();
        scheduledAt.clear();
        scheduledFutures.clear();

        Clock fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
        registry = new StudyRoomOwnerConnectionRegistry();

        lookupRetryCoordinator = new StudyRoomOwnerLookupRetryCoordinator(
                registry,
                roomMemberRepository,
                txService,
                taskScheduler,
                fixedClock,
                30L,
                2L
        );

        graceCoordinator = new StudyRoomOwnerOfflineGraceCoordinator(
                registry,
                txService,
                taskScheduler,
                fixedClock,
                30L,
                2L
        );

        ApplicationEventPublisher publisher = event -> {
            if (event instanceof StudyRoomOwnerConnectionChangedEvent changed) {
                graceCoordinator.onOwnerConnectionChanged(changed);
                lookupRetryCoordinator.onOwnerConnectionChanged(changed);
            } else if (event instanceof StudyRoomOwnerLookupFailedEvent failed) {
                lookupRetryCoordinator.onLookupFailed(failed);
            }
        };

        listener = new StudyRoomOwnerStompConnectionListener(
                registry,
                roomMemberRepository,
                publisher,
                fixedClock
        );
    }

    private void stubNormalScheduler() {
        when(taskScheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenAnswer(invocation -> {
                    scheduledTasks.add(invocation.getArgument(0));
                    scheduledAt.add(invocation.getArgument(1));
                    ScheduledFuture<?> future = mock(ScheduledFuture.class);
                    scheduledFutures.add(future);
                    return future;
                });
    }

    private Message<byte[]> message(StompCommand command, String sessionId) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setSessionId(sessionId);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private void connect(UUID memberId, String sessionId) {
        Principal principal = memberId::toString;
        listener.onConnected(new SessionConnectedEvent(
                this,
                message(StompCommand.CONNECTED, sessionId),
                principal
        ));
    }

    private void disconnect(UUID memberId, String sessionId) {
        Principal principal = memberId::toString;
        listener.onDisconnected(new SessionDisconnectEvent(
                this,
                message(StompCommand.DISCONNECT, sessionId),
                sessionId,
                CloseStatus.NORMAL,
                principal
        ));
    }

    // =========================================================================
    // Path A: Initial DB lookup failure & concurrency/policy verification
    // =========================================================================

    @Test
    void pathA_initialLookupFailure_schedulesAtOriginalGraceDeadline_andRecoversOnce() {
        stubNormalScheduler();

        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID))
                .thenThrow(new DataAccessResourceFailureException("DB transient outage"))
                .thenReturn(Optional.of(ROOM_ID));
        when(txService.pauseForOwnerOffline(ROOM_ID, OWNER_ID)).thenReturn(true);

        connect(OWNER_ID, "tab-1");
        connect(OWNER_ID, "tab-2");

        // Closing one of two tabs must keep owner online
        disconnect(OWNER_ID, "tab-1");
        assertThat(registry.isOnline(OWNER_ID)).isTrue();
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isFalse();
        assertThat(graceCoordinator.hasPending(ROOM_ID)).isFalse();

        // Last disconnect triggers DB lookup failure -> StudyRoomOwnerLookupFailedEvent
        disconnect(OWNER_ID, "tab-2");
        assertThat(registry.isOnline(OWNER_ID)).isFalse();
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isTrue();
        assertThat(graceCoordinator.hasPending(ROOM_ID)).isFalse();
        assertThat(scheduledAt).containsExactly(NOW.plusSeconds(30));

        // Duplicate disconnect must be ignored
        disconnect(OWNER_ID, "tab-2");
        assertThat(scheduledTasks).hasSize(1);

        // Execute scheduled recovery after DB recovers
        scheduledTasks.getFirst().run();

        verify(roomMemberRepository, times(3))
                .findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE);
        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, OWNER_ID);
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isFalse();
    }

    @Test
    void pathA_lookupFailure_pauseTxFailure_retriesAfter2s_withoutGraceCoordinatorDuplicate() {
        stubNormalScheduler();

        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID))
                .thenThrow(new DataAccessResourceFailureException("initial lookup failure"))
                .thenReturn(Optional.of(ROOM_ID))
                .thenReturn(Optional.of(ROOM_ID));
        when(txService.pauseForOwnerOffline(ROOM_ID, OWNER_ID))
                .thenThrow(new DataAccessResourceFailureException("pause tx failure"))
                .thenReturn(true);

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");

        assertThat(graceCoordinator.hasPending(ROOM_ID)).isFalse();
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isTrue();
        assertThat(scheduledAt).containsExactly(NOW.plusSeconds(30));

        // 1st run: lookup succeeds, pause throws -> reschedules after 2s
        scheduledTasks.get(0).run();
        assertThat(scheduledTasks).hasSize(2);
        assertThat(scheduledAt.get(1)).isEqualTo(NOW.plusSeconds(2));
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isTrue();

        // 2nd run: pause succeeds
        scheduledTasks.get(1).run();
        verify(txService, times(2)).pauseForOwnerOffline(ROOM_ID, OWNER_ID);
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isFalse();
    }

    @Test
    void pathA_independentOwners_andReconnectInvalidatesStaleGenerationOnlyForThatOwner() {
        stubNormalScheduler();

        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID))
                .thenThrow(new DataAccessResourceFailureException("owner1 lookup fail"))
                .thenReturn(Optional.of(ROOM_ID));
        when(roomMemberRepository.findActiveOwnedRoomId(OTHER_OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(OTHER_ROOM_ID))
                .thenThrow(new DataAccessResourceFailureException("owner2 lookup fail"))
                .thenReturn(Optional.of(OTHER_ROOM_ID));
        when(txService.pauseForOwnerOffline(OTHER_ROOM_ID, OTHER_OWNER_ID)).thenReturn(true);

        connect(OWNER_ID, "o1-tab");
        connect(OTHER_OWNER_ID, "o2-tab");

        disconnect(OWNER_ID, "o1-tab");
        disconnect(OTHER_OWNER_ID, "o2-tab");

        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isTrue();
        assertThat(lookupRetryCoordinator.hasPending(OTHER_OWNER_ID)).isTrue();

        // Owner 1 reconnects; owner 2 stays offline
        connect(OWNER_ID, "o1-tab-2");
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isFalse();
        assertThat(lookupRetryCoordinator.hasPending(OTHER_OWNER_ID)).isTrue();

        // Run both scheduled tasks
        scheduledTasks.get(0).run();
        scheduledTasks.get(1).run();

        verify(txService, never()).pauseForOwnerOffline(ROOM_ID, OWNER_ID);
        verify(txService, times(1)).pauseForOwnerOffline(OTHER_ROOM_ID, OTHER_OWNER_ID);
    }

    @Test
    void pathA_closedRoomOrOwnershipLost_isNoOpOnRecovery() {
        stubNormalScheduler();

        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID))
                .thenThrow(new DataAccessResourceFailureException("initial lookup fail"))
                .thenReturn(Optional.empty());

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");

        scheduledTasks.getFirst().run();

        verifyNoInteractions(txService);
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isFalse();
    }

    // =========================================================================
    // Path B: TaskScheduler.schedule() registration failures & reconcile recovery
    // =========================================================================

    @Test
    void pathB_lookupRetry_initialScheduleThrowsException_dropsPendingAndNeverRecovers() {
        AtomicInteger calls = new AtomicInteger();
        when(taskScheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenAnswer(invocation -> {
                    if (calls.incrementAndGet() == 1) {
                        throw new TaskRejectedException("scheduler temporarily full");
                    }
                    scheduledTasks.add(invocation.getArgument(0));
                    scheduledAt.add(invocation.getArgument(1));
                    return mock(ScheduledFuture.class);
                });

        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID))
                .thenThrow(new DataAccessResourceFailureException("DB transient outage"))
                .thenReturn(Optional.of(ROOM_ID));
        when(txService.pauseForOwnerOffline(ROOM_ID, OWNER_ID)).thenReturn(true);

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");

        // Duplicate DISCONNECT is still ignored by registry
        disconnect(OWNER_ID, "tab-1");

        assertThat(registry.isOnline(OWNER_ID)).isFalse();
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID))
                .as("Initial lookup-retry schedule exception must not permanently drop pending recovery")
                .isTrue();
        assertThat(lookupRetryCoordinator.hasUnscheduledPending(OWNER_ID)).isTrue();

        // Scheduler recovered -> reconcile sweep reschedules once
        lookupRetryCoordinator.reconcileUnscheduled();
        lookupRetryCoordinator.reconcileUnscheduled();

        assertThat(lookupRetryCoordinator.hasUnscheduledPending(OWNER_ID)).isFalse();
        assertThat(scheduledTasks).hasSize(1);
        assertThat(scheduledAt).containsExactly(NOW.plusSeconds(30));

        scheduledTasks.getFirst().run();

        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, OWNER_ID);
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isFalse();
    }

    @Test
    void pathB_lookupRetry_initialScheduleReturnsNull_dropsPendingAndNeverRecovers() {
        AtomicInteger calls = new AtomicInteger();
        when(taskScheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenAnswer(invocation -> {
                    if (calls.incrementAndGet() == 1) {
                        return null;
                    }
                    scheduledTasks.add(invocation.getArgument(0));
                    scheduledAt.add(invocation.getArgument(1));
                    return mock(ScheduledFuture.class);
                });

        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID))
                .thenThrow(new DataAccessResourceFailureException("DB transient outage"))
                .thenReturn(Optional.of(ROOM_ID));
        when(txService.pauseForOwnerOffline(ROOM_ID, OWNER_ID)).thenReturn(true);

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");

        assertThat(registry.isOnline(OWNER_ID)).isFalse();
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID))
                .as("Initial lookup-retry schedule returning null must not permanently drop pending recovery")
                .isTrue();
        assertThat(lookupRetryCoordinator.hasUnscheduledPending(OWNER_ID)).isTrue();

        lookupRetryCoordinator.reconcileUnscheduled();
        assertThat(lookupRetryCoordinator.hasUnscheduledPending(OWNER_ID)).isFalse();
        assertThat(scheduledTasks).hasSize(1);

        scheduledTasks.getFirst().run();

        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, OWNER_ID);
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isFalse();
    }

    @Test
    void pathB_lookupRetry_retryScheduleThrowsException_dropsPendingAndNeverRecovers() {
        AtomicInteger calls = new AtomicInteger();
        when(taskScheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenAnswer(invocation -> {
                    int n = calls.incrementAndGet();
                    if (n == 2) {
                        throw new TaskRejectedException("scheduler rejected retry");
                    }
                    scheduledTasks.add(invocation.getArgument(0));
                    scheduledAt.add(invocation.getArgument(1));
                    return mock(ScheduledFuture.class);
                });

        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID))
                .thenThrow(new DataAccessResourceFailureException("initial lookup fail"))
                .thenThrow(new DataAccessResourceFailureException("still failing during recovery"))
                .thenReturn(Optional.of(ROOM_ID));
        when(txService.pauseForOwnerOffline(ROOM_ID, OWNER_ID)).thenReturn(true);

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isTrue();

        // Execute 1st scheduled recovery -> DB throws -> retry schedule() throws
        scheduledTasks.getFirst().run();

        assertThat(registry.isOnline(OWNER_ID)).isFalse();
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID))
                .as("Lookup-retry reschedule exception must not permanently drop pending recovery")
                .isTrue();
        assertThat(lookupRetryCoordinator.hasUnscheduledPending(OWNER_ID)).isTrue();

        // Reconcile reschedules at retry target -> DB recovered -> pauses once
        lookupRetryCoordinator.reconcileUnscheduled();
        assertThat(lookupRetryCoordinator.hasUnscheduledPending(OWNER_ID)).isFalse();
        assertThat(scheduledTasks).hasSize(2);
        assertThat(scheduledAt.get(1)).isEqualTo(NOW.plusSeconds(2));

        scheduledTasks.get(1).run();

        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, OWNER_ID);
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isFalse();
    }

    @Test
    void pathB_lookupRetry_retryScheduleReturnsNull_dropsPendingAndNeverRecovers() {
        AtomicInteger calls = new AtomicInteger();
        when(taskScheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenAnswer(invocation -> {
                    int n = calls.incrementAndGet();
                    if (n == 2) {
                        return null;
                    }
                    scheduledTasks.add(invocation.getArgument(0));
                    scheduledAt.add(invocation.getArgument(1));
                    return mock(ScheduledFuture.class);
                });

        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID))
                .thenThrow(new DataAccessResourceFailureException("initial lookup fail"))
                .thenThrow(new DataAccessResourceFailureException("still failing during recovery"))
                .thenReturn(Optional.of(ROOM_ID));
        when(txService.pauseForOwnerOffline(ROOM_ID, OWNER_ID)).thenReturn(true);

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");

        scheduledTasks.getFirst().run();

        assertThat(registry.isOnline(OWNER_ID)).isFalse();
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID))
                .as("Lookup-retry reschedule returning null must not permanently drop pending recovery")
                .isTrue();
        assertThat(lookupRetryCoordinator.hasUnscheduledPending(OWNER_ID)).isTrue();

        lookupRetryCoordinator.reconcileUnscheduled();
        assertThat(scheduledTasks).hasSize(2);

        scheduledTasks.get(1).run();

        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, OWNER_ID);
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isFalse();
    }

    @Test
    void pathB_graceCoordinator_initialScheduleThrowsException_dropsPendingAndNeverRecovers() {
        AtomicInteger calls = new AtomicInteger();
        when(taskScheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenAnswer(invocation -> {
                    if (calls.incrementAndGet() == 1) {
                        throw new TaskRejectedException("scheduler temporarily full");
                    }
                    scheduledTasks.add(invocation.getArgument(0));
                    scheduledAt.add(invocation.getArgument(1));
                    return mock(ScheduledFuture.class);
                });

        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID));
        when(txService.pauseForOwnerOffline(ROOM_ID, OWNER_ID)).thenReturn(true);

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");

        assertThat(registry.isOnline(OWNER_ID)).isFalse();
        assertThat(graceCoordinator.hasPending(ROOM_ID))
                .as("Initial grace schedule exception must not permanently drop pending grace pause")
                .isTrue();
        assertThat(graceCoordinator.hasUnscheduledPending(ROOM_ID)).isTrue();

        graceCoordinator.reconcileUnscheduled();
        graceCoordinator.reconcileUnscheduled();
        assertThat(graceCoordinator.hasUnscheduledPending(ROOM_ID)).isFalse();
        assertThat(scheduledTasks).hasSize(1);
        assertThat(scheduledAt).containsExactly(NOW.plusSeconds(30));

        scheduledTasks.getFirst().run();

        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, OWNER_ID);
        assertThat(graceCoordinator.hasPending(ROOM_ID)).isFalse();
    }

    @Test
    void pathB_graceCoordinator_initialScheduleReturnsNull_dropsPendingAndNeverRecovers() {
        AtomicInteger calls = new AtomicInteger();
        when(taskScheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenAnswer(invocation -> {
                    if (calls.incrementAndGet() == 1) {
                        return null;
                    }
                    scheduledTasks.add(invocation.getArgument(0));
                    scheduledAt.add(invocation.getArgument(1));
                    return mock(ScheduledFuture.class);
                });

        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID));
        when(txService.pauseForOwnerOffline(ROOM_ID, OWNER_ID)).thenReturn(true);

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");

        assertThat(registry.isOnline(OWNER_ID)).isFalse();
        assertThat(graceCoordinator.hasPending(ROOM_ID))
                .as("Initial grace schedule returning null must not permanently drop pending grace pause")
                .isTrue();
        assertThat(graceCoordinator.hasUnscheduledPending(ROOM_ID)).isTrue();

        graceCoordinator.reconcileUnscheduled();
        assertThat(scheduledTasks).hasSize(1);

        scheduledTasks.getFirst().run();

        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, OWNER_ID);
        assertThat(graceCoordinator.hasPending(ROOM_ID)).isFalse();
    }

    @Test
    void pathB_graceCoordinator_pauseRetryScheduleThrowsException_dropsPendingAndNeverRecovers() {
        AtomicInteger calls = new AtomicInteger();
        when(taskScheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenAnswer(invocation -> {
                    int n = calls.incrementAndGet();
                    if (n == 2) {
                        throw new TaskRejectedException("scheduler rejected pause retry");
                    }
                    scheduledTasks.add(invocation.getArgument(0));
                    scheduledAt.add(invocation.getArgument(1));
                    return mock(ScheduledFuture.class);
                });

        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID));
        when(txService.pauseForOwnerOffline(ROOM_ID, OWNER_ID))
                .thenThrow(new DataAccessResourceFailureException("DB pause failure"))
                .thenReturn(true);

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");
        assertThat(graceCoordinator.hasPending(ROOM_ID)).isTrue();

        // Execute grace expiry -> pause throws -> retry schedule throws
        scheduledTasks.getFirst().run();

        assertThat(registry.isOnline(OWNER_ID)).isFalse();
        assertThat(graceCoordinator.hasPending(ROOM_ID))
                .as("Pause-retry schedule exception must not permanently drop pending grace pause")
                .isTrue();
        assertThat(graceCoordinator.hasUnscheduledPending(ROOM_ID)).isTrue();

        graceCoordinator.reconcileUnscheduled();
        assertThat(scheduledTasks).hasSize(2);
        assertThat(scheduledAt.get(1)).isEqualTo(NOW.plusSeconds(2));

        scheduledTasks.get(1).run();

        verify(txService, times(2)).pauseForOwnerOffline(ROOM_ID, OWNER_ID);
        assertThat(graceCoordinator.hasPending(ROOM_ID)).isFalse();
    }

    @Test
    void pathB_graceCoordinator_pauseRetryScheduleReturnsNull_dropsPendingAndNeverRecovers() {
        AtomicInteger calls = new AtomicInteger();
        when(taskScheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenAnswer(invocation -> {
                    int n = calls.incrementAndGet();
                    if (n == 2) {
                        return null;
                    }
                    scheduledTasks.add(invocation.getArgument(0));
                    scheduledAt.add(invocation.getArgument(1));
                    return mock(ScheduledFuture.class);
                });

        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID));
        when(txService.pauseForOwnerOffline(ROOM_ID, OWNER_ID))
                .thenThrow(new DataAccessResourceFailureException("DB pause failure"))
                .thenReturn(true);

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");

        scheduledTasks.getFirst().run();

        assertThat(registry.isOnline(OWNER_ID)).isFalse();
        assertThat(graceCoordinator.hasPending(ROOM_ID))
                .as("Pause-retry schedule returning null must not permanently drop pending grace pause")
                .isTrue();
        assertThat(graceCoordinator.hasUnscheduledPending(ROOM_ID)).isTrue();

        graceCoordinator.reconcileUnscheduled();
        assertThat(scheduledTasks).hasSize(2);

        scheduledTasks.get(1).run();

        verify(txService, times(2)).pauseForOwnerOffline(ROOM_ID, OWNER_ID);
        assertThat(graceCoordinator.hasPending(ROOM_ID)).isFalse();
    }

    // =========================================================================
    // Additional edge cases: reconnect while unscheduled, repeated failures, shutdown
    // =========================================================================

    @Test
    void pathB_reconnectWhileUnscheduled_clearsPendingAndNeverPauses() {
        when(taskScheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenThrow(new TaskRejectedException("scheduler down"));
        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID))
                .thenThrow(new DataAccessResourceFailureException("lookup fail"))
                .thenReturn(Optional.of(ROOM_ID));

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");

        assertThat(lookupRetryCoordinator.hasUnscheduledPending(OWNER_ID)).isTrue();

        // Owner reconnects while task is still unscheduled
        connect(OWNER_ID, "tab-2");

        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isFalse();

        // Reconcile sweep must not schedule or pause anything
        lookupRetryCoordinator.reconcileUnscheduled();
        verify(taskScheduler, times(1)).schedule(any(Runnable.class), any(Instant.class));
        verifyNoInteractions(txService);
    }

    @Test
    void pathB_repeatedSchedulerRejections_retainsSingleEntryAndRecoversOnceHealthy() {
        AtomicInteger calls = new AtomicInteger();
        when(taskScheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenAnswer(invocation -> {
                    int n = calls.incrementAndGet();
                    if (n <= 2) {
                        throw new TaskRejectedException("still down #" + n);
                    }
                    scheduledTasks.add(invocation.getArgument(0));
                    scheduledAt.add(invocation.getArgument(1));
                    return mock(ScheduledFuture.class);
                });
        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID));
        when(txService.pauseForOwnerOffline(ROOM_ID, OWNER_ID)).thenReturn(true);

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");
        assertThat(graceCoordinator.hasUnscheduledPending(ROOM_ID)).isTrue();

        // 1st reconcile still fails -> remains unscheduled (no tight loop)
        graceCoordinator.reconcileUnscheduled();
        assertThat(graceCoordinator.hasUnscheduledPending(ROOM_ID)).isTrue();
        assertThat(scheduledTasks).isEmpty();

        // 2nd reconcile succeeds -> scheduled once
        graceCoordinator.reconcileUnscheduled();
        assertThat(graceCoordinator.hasUnscheduledPending(ROOM_ID)).isFalse();
        assertThat(scheduledTasks).hasSize(1);

        scheduledTasks.getFirst().run();
        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, OWNER_ID);
        assertThat(graceCoordinator.hasPending(ROOM_ID)).isFalse();
    }

    @Test
    void pathB_shutdownClearsPendingAndStopsRetainingRejectedTasks() {
        when(taskScheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenThrow(new TaskRejectedException("shutdown rejection"));
        when(roomMemberRepository.findActiveOwnedRoomId(OWNER_ID, StudyRoomStatus.ACTIVE))
                .thenReturn(Optional.of(ROOM_ID));

        connect(OWNER_ID, "tab-1");
        disconnect(OWNER_ID, "tab-1");
        assertThat(graceCoordinator.hasUnscheduledPending(ROOM_ID)).isTrue();

        graceCoordinator.shutdown();
        lookupRetryCoordinator.shutdown();

        assertThat(graceCoordinator.hasPending(ROOM_ID)).isFalse();
        assertThat(lookupRetryCoordinator.hasPending(OWNER_ID)).isFalse();

        // Reconcile after shutdown must do nothing
        graceCoordinator.reconcileUnscheduled();
        lookupRetryCoordinator.reconcileUnscheduled();
        verify(taskScheduler, times(1)).schedule(any(Runnable.class), any(Instant.class));
    }
}
