package com.notgae.backend.realtime.presence.service;

import com.notgae.backend.realtime.event.StudyRoomOwnerConnectionChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomOwnerLookupFailedEvent;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.watch.service.StudyRoomOwnerOfflineTxService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Delayed;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class StudyRoomOwnerSchedulerOrderingTest {

    private static final Long ROOM_ID = 7L;
    private static final Instant NOW = Instant.parse("2026-11-26T12:00:00Z");

    /**
     * 테스트용 동일 스레드 즉시 실행 Scheduler.
     * schedule() 내부에서 Runnable을 동기적으로 즉시 실행하고 완료된 ScheduledFuture를 반환한다.
     */
    private static TaskScheduler immediateSameThreadScheduler() {
        TaskScheduler scheduler = mock(TaskScheduler.class);
        when(scheduler.schedule(any(Runnable.class), any(Instant.class))).thenAnswer(inv -> {
            Runnable task = inv.getArgument(0);
            task.run();
            return completedFuture();
        });
        return scheduler;
    }

    private static ScheduledFuture<Object> completedFuture() {
        CompletableFuture<Object> done = CompletableFuture.completedFuture(null);
        return new ScheduledFuture<>() {
            @Override public long getDelay(TimeUnit unit) { return 0; }
            @Override public int compareTo(Delayed o) { return 0; }
            @Override public boolean cancel(boolean mayInterruptIfRunning) { return false; }
            @Override public boolean isCancelled() { return false; }
            @Override public boolean isDone() { return true; }
            @Override public Object get() { return done.join(); }
            @Override public Object get(long timeout, TimeUnit unit) { return done.join(); }
        };
    }

    // =========================================================================
    // 1~2. 실제 운영 ThreadPoolTaskScheduler (비동기 / 만료 시각 즉시 실행)
    // =========================================================================

    @Test
    @DisplayName("POST-07 [운영 ThreadPoolTaskScheduler]: 만료 시각 예약의 비동기 빠른 실행에서도 pending 등록 후 정상 실행된다")
    void graceCoordinator_realThreadPoolScheduler_pastExecuteAtRunsCleanly() throws Exception {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(2);
        scheduler.setThreadNamePrefix("post07-test-");
        scheduler.initialize();

        try {
            StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
            StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
            CountDownLatch paused = new CountDownLatch(1);
            when(txService.pauseForOwnerOffline(ROOM_ID, UUID.fromString("11111111-1111-1111-1111-111111111111")))
                    .thenAnswer(inv -> {
                        paused.countDown();
                        return true;
                    });

            UUID ownerId = UUID.fromString("11111111-1111-1111-1111-111111111111");
            // Clock이 과거 시각을 가리키도록 하여 NOW + 30s도 실제 wall-clock 기준 이미 만료된 시각으로 예약되게 한다.
            Clock pastClock = Clock.fixed(Instant.now().minusSeconds(60), ZoneOffset.UTC);

            StudyRoomOwnerOfflineGraceCoordinator coordinator =
                    new StudyRoomOwnerOfflineGraceCoordinator(registry, txService, scheduler, pastClock, 30, 2);

            registry.connected("s1", ownerId);
            var offline = registry.disconnected("s1").orElseThrow();

            coordinator.onOwnerConnectionChanged(
                    new StudyRoomOwnerConnectionChangedEvent(ROOM_ID, ownerId, false, offline.generation())
            );

            assertThat(paused.await(3, TimeUnit.SECONDS)).isTrue();
            assertThat(coordinator.hasPending(ROOM_ID)).isFalse();
            verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, ownerId);
        } finally {
            scheduler.shutdown();
        }
    }

    // =========================================================================
    // 3. 동일 스레드 즉시 실행 Scheduler (GraceCoordinator & LookupRetryCoordinator)
    // =========================================================================

    @Test
    @DisplayName("POST-07 [GraceCoordinator 동기 Scheduler]: 즉시 실행 시 pause가 누락되지 않고 완료된 Future가 pending에 남지 않는다")
    void graceCoordinator_sameThreadScheduler_executesPauseAndLeavesNoZombiePending() {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        TaskScheduler syncScheduler = immediateSameThreadScheduler();

        StudyRoomOwnerOfflineGraceCoordinator coordinator =
                new StudyRoomOwnerOfflineGraceCoordinator(registry, txService, syncScheduler, Clock.fixed(NOW, ZoneOffset.UTC), 30, 2);

        UUID ownerId = UUID.randomUUID();
        registry.connected("s1", ownerId);
        var offline = registry.disconnected("s1").orElseThrow();

        coordinator.onOwnerConnectionChanged(
                new StudyRoomOwnerConnectionChangedEvent(ROOM_ID, ownerId, false, offline.generation())
        );

        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, ownerId);
        assertThat(coordinator.hasPending(ROOM_ID)).isFalse();
    }

    @Test
    @DisplayName("POST-07 [LookupRetryCoordinator 동기 Scheduler]: 즉시 실행 시 복구가 누락되지 않고 완료된 Future가 pending에 남지 않는다")
    void lookupRetryCoordinator_sameThreadScheduler_executesRecoveryAndLeavesNoZombiePending() {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomMemberRepository memberRepo = mock(StudyRoomMemberRepository.class);
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        TaskScheduler syncScheduler = immediateSameThreadScheduler();

        UUID ownerId = UUID.randomUUID();
        when(memberRepo.findActiveOwnedRoomId(ownerId, StudyRoomStatus.ACTIVE)).thenReturn(Optional.of(ROOM_ID));

        StudyRoomOwnerLookupRetryCoordinator coordinator =
                new StudyRoomOwnerLookupRetryCoordinator(registry, memberRepo, txService, syncScheduler, Clock.fixed(NOW, ZoneOffset.UTC), 30, 2);

        registry.connected("s1", ownerId);
        var offline = registry.disconnected("s1").orElseThrow();

        coordinator.onLookupFailed(new StudyRoomOwnerLookupFailedEvent(ownerId, offline.generation(), NOW));

        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, ownerId);
        assertThat(coordinator.hasPending(ownerId)).isFalse();
    }

    // =========================================================================
    // 4~5 & 8. null/예외 반환 후 reconcileUnscheduled() + 동기 실행 시 좀비 pending 방지
    // =========================================================================

    @Test
    @DisplayName("POST-07 [GraceCoordinator]: schedule 실패(예외/null) 후 reconcileUnscheduled 동기 실행 시 완료된 Future가 재등록되지 않는다")
    void graceCoordinator_reconcileWithSameThreadScheduler_doesNotReinsertCompletedFuture() {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        AtomicInteger call = new AtomicInteger();
        when(scheduler.schedule(any(Runnable.class), any(Instant.class))).thenAnswer(inv -> {
            int n = call.incrementAndGet();
            if (n == 1) {
                return null; // 1회차: null 반환 -> 미예약 pending 보존
            }
            if (n == 2) {
                throw new RuntimeException("transient failure"); // 2회차: 예외 -> 미예약 pending 유지
            }
            // 3회차: 즉시 실행
            Runnable task = inv.getArgument(0);
            task.run();
            return completedFuture();
        });

        StudyRoomOwnerOfflineGraceCoordinator coordinator =
                new StudyRoomOwnerOfflineGraceCoordinator(registry, txService, scheduler, Clock.fixed(NOW, ZoneOffset.UTC), 30, 2);

        UUID ownerId = UUID.randomUUID();
        registry.connected("s1", ownerId);
        var offline = registry.disconnected("s1").orElseThrow();

        coordinator.onOwnerConnectionChanged(
                new StudyRoomOwnerConnectionChangedEvent(ROOM_ID, ownerId, false, offline.generation())
        );
        assertThat(coordinator.hasUnscheduledPending(ROOM_ID)).isTrue();

        coordinator.reconcileUnscheduled();
        assertThat(coordinator.hasUnscheduledPending(ROOM_ID)).isTrue();

        coordinator.reconcileUnscheduled();
        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, ownerId);
        assertThat(coordinator.hasPending(ROOM_ID)).isFalse();
        assertThat(coordinator.hasUnscheduledPending(ROOM_ID)).isFalse();
    }

    @Test
    @DisplayName("POST-07 [LookupRetryCoordinator]: schedule 실패 후 reconcileUnscheduled 동기 실행 시 완료된 Future가 재등록되지 않는다")
    void lookupRetryCoordinator_reconcileWithSameThreadScheduler_doesNotReinsertCompletedFuture() {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomMemberRepository memberRepo = mock(StudyRoomMemberRepository.class);
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        AtomicBoolean failFirst = new AtomicBoolean(true);
        when(scheduler.schedule(any(Runnable.class), any(Instant.class))).thenAnswer(inv -> {
            if (failFirst.compareAndSet(true, false)) {
                throw new RuntimeException("transient failure");
            }
            Runnable task = inv.getArgument(0);
            task.run();
            return completedFuture();
        });

        UUID ownerId = UUID.randomUUID();
        when(memberRepo.findActiveOwnedRoomId(ownerId, StudyRoomStatus.ACTIVE)).thenReturn(Optional.of(ROOM_ID));

        StudyRoomOwnerLookupRetryCoordinator coordinator =
                new StudyRoomOwnerLookupRetryCoordinator(registry, memberRepo, txService, scheduler, Clock.fixed(NOW, ZoneOffset.UTC), 30, 2);

        registry.connected("s1", ownerId);
        var offline = registry.disconnected("s1").orElseThrow();

        coordinator.onLookupFailed(new StudyRoomOwnerLookupFailedEvent(ownerId, offline.generation(), NOW));
        assertThat(coordinator.hasUnscheduledPending(ownerId)).isTrue();

        coordinator.reconcileUnscheduled();
        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, ownerId);
        assertThat(coordinator.hasPending(ownerId)).isFalse();
    }

    // =========================================================================
    // 동기 실행 중 DB 실패 시 무한 재귀(StackOverflowError) 방지 및 미예약 재시도 보존
    // =========================================================================

    @Test
    @DisplayName("POST-07 [GraceCoordinator 동기 Scheduler]: DB 실패 시 재귀 호출로 StackOverflow가 발생하지 않고 미예약 재시도로 보존된다")
    void graceCoordinator_sameThreadScheduler_dbFailureDoesNotRecurseInfinitely() {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        when(txService.pauseForOwnerOffline(any(), any()))
                .thenThrow(new IllegalStateException("DB down"))
                .thenReturn(true);
        TaskScheduler syncScheduler = immediateSameThreadScheduler();

        StudyRoomOwnerOfflineGraceCoordinator coordinator =
                new StudyRoomOwnerOfflineGraceCoordinator(registry, txService, syncScheduler, Clock.fixed(NOW, ZoneOffset.UTC), 30, 2);

        UUID ownerId = UUID.randomUUID();
        registry.connected("s1", ownerId);
        var offline = registry.disconnected("s1").orElseThrow();

        coordinator.onOwnerConnectionChanged(
                new StudyRoomOwnerConnectionChangedEvent(ROOM_ID, ownerId, false, offline.generation())
        );

        // 재귀 폭주 없이 1회 시도 후 미예약 재시도 항목으로 보존되어야 함
        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, ownerId);
        assertThat(coordinator.hasUnscheduledPending(ROOM_ID)).isTrue();

        // 다음 reconcile sweep에서 정상 재시도 후 완료
        coordinator.reconcileUnscheduled();
        verify(txService, times(2)).pauseForOwnerOffline(ROOM_ID, ownerId);
        assertThat(coordinator.hasPending(ROOM_ID)).isFalse();
    }

    @Test
    @DisplayName("POST-07 [LookupRetryCoordinator 동기 Scheduler]: DB 실패 시 재귀 호출로 StackOverflow가 발생하지 않고 미예약 재시도로 보존된다")
    void lookupRetryCoordinator_sameThreadScheduler_dbFailureDoesNotRecurseInfinitely() {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomMemberRepository memberRepo = mock(StudyRoomMemberRepository.class);
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        UUID ownerId = UUID.randomUUID();
        when(memberRepo.findActiveOwnedRoomId(ownerId, StudyRoomStatus.ACTIVE))
                .thenThrow(new IllegalStateException("DB down"))
                .thenReturn(Optional.of(ROOM_ID));
        TaskScheduler syncScheduler = immediateSameThreadScheduler();

        StudyRoomOwnerLookupRetryCoordinator coordinator =
                new StudyRoomOwnerLookupRetryCoordinator(registry, memberRepo, txService, syncScheduler, Clock.fixed(NOW, ZoneOffset.UTC), 30, 2);

        registry.connected("s1", ownerId);
        var offline = registry.disconnected("s1").orElseThrow();

        coordinator.onLookupFailed(new StudyRoomOwnerLookupFailedEvent(ownerId, offline.generation(), NOW));

        verify(memberRepo, times(1)).findActiveOwnedRoomId(ownerId, StudyRoomStatus.ACTIVE);
        assertThat(coordinator.hasUnscheduledPending(ownerId)).isTrue();

        coordinator.reconcileUnscheduled();
        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, ownerId);
        assertThat(coordinator.hasPending(ownerId)).isFalse();
    }

    // =========================================================================
    // 6~7 & 9~10. 예약 중 방장 재접속 / 최신 generation 교체 / shutdown 경쟁 방어
    // =========================================================================

    @Test
    @DisplayName("POST-07 [GraceCoordinator]: schedule 직후 방장 재접속 및 shutdown 시 이전 예약이 실행되거나 덮어쓰지 않는다")
    void graceCoordinator_reconnectAndShutdown_preventStaleExecution() {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        ScheduledFuture<?> future1 = mock(ScheduledFuture.class);
        ScheduledFuture<?> future2 = mock(ScheduledFuture.class);
        Runnable[] captured = new Runnable[2];
        AtomicInteger idx = new AtomicInteger();

        when(scheduler.schedule(any(Runnable.class), any(Instant.class))).thenAnswer(inv -> {
            int i = idx.getAndIncrement();
            captured[i] = inv.getArgument(0);
            return i == 0 ? future1 : future2;
        });

        StudyRoomOwnerOfflineGraceCoordinator coordinator =
                new StudyRoomOwnerOfflineGraceCoordinator(registry, txService, scheduler, Clock.fixed(NOW, ZoneOffset.UTC), 30, 2);

        UUID ownerId = UUID.randomUUID();
        registry.connected("s1", ownerId);
        var off1 = registry.disconnected("s1").orElseThrow();
        coordinator.onOwnerConnectionChanged(new StudyRoomOwnerConnectionChangedEvent(ROOM_ID, ownerId, false, off1.generation()));

        // 방장 재접속 후 다시 오프라인 (더 최신 generation)
        var on2 = registry.connected("s2", ownerId).orElseThrow();
        coordinator.onOwnerConnectionChanged(new StudyRoomOwnerConnectionChangedEvent(ROOM_ID, ownerId, true, on2.generation()));
        var off2 = registry.disconnected("s2").orElseThrow();
        coordinator.onOwnerConnectionChanged(new StudyRoomOwnerConnectionChangedEvent(ROOM_ID, ownerId, false, off2.generation()));

        // 이전 generation 작업이 늦게 실행돼도 무시되고 최신 pending 유지
        captured[0].run();
        verifyNoInteractions(txService);
        assertThat(coordinator.hasPending(ROOM_ID)).isTrue();

        // shutdown 이후에는 최신 작업도 실행되지 않음
        coordinator.shutdown();
        assertThat(coordinator.hasPending(ROOM_ID)).isFalse();
        verify(future2).cancel(false);
        captured[1].run();
        verifyNoInteractions(txService);
    }
}
