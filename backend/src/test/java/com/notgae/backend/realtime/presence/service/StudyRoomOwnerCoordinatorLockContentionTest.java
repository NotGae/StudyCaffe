package com.notgae.backend.realtime.presence.service;

import com.notgae.backend.realtime.event.StudyRoomOwnerConnectionChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomOwnerLookupFailedEvent;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.watch.service.StudyRoomOwnerOfflineTxService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.TaskScheduler;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StudyRoomOwnerCoordinatorLockContentionTest {

    private static final Instant NOW = Instant.parse("2026-11-26T08:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    @DisplayName("POST-04: Owner A의 MemberState 락 점유 중 GraceCoordinator가 Owner B 이벤트를 블로킹하지 않는다")
    void graceCoordinator_ownerBEventNotBlocked_whenOwnerAMemberStateHeldBySlowDbTx() throws Exception {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        when(scheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenAnswer(inv -> mock(ScheduledFuture.class));

        StudyRoomOwnerOfflineGraceCoordinator coordinator =
                new StudyRoomOwnerOfflineGraceCoordinator(registry, txService, scheduler, FIXED_CLOCK, 30, 2);

        UUID ownerA = UUID.randomUUID();
        UUID ownerB = UUID.randomUUID();

        registry.connected("session-a1", ownerA);
        registry.connected("session-b1", ownerB);
        var offlineB = registry.disconnected("session-b1").orElseThrow();

        CountDownLatch ownerALockHeld = new CountDownLatch(1);
        CountDownLatch releaseOwnerALock = new CountDownLatch(1);
        CountDownLatch thread2Done = new CountDownLatch(1);
        AtomicReference<Thread> thread2Ref = new AtomicReference<>();

        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            Future<?> ownerADbTask = pool.submit(() -> registry.runIfOnline(ownerA, () -> {
                ownerALockHeld.countDown();
                awaitQuietly(releaseOwnerALock);
            }));
            assertThat(ownerALockHeld.await(3, TimeUnit.SECONDS)).isTrue();

            Future<?> ownerAEventTask = pool.submit(() -> {
                thread2Ref.set(Thread.currentThread());
                try {
                    coordinator.onOwnerConnectionChanged(
                            new StudyRoomOwnerConnectionChangedEvent(100L, ownerA, false, 1L)
                    );
                } finally {
                    thread2Done.countDown();
                }
            });

            waitUntilFinishedOrBlocked(thread2Ref, thread2Done);

            Future<?> ownerBEventTask = pool.submit(() ->
                    coordinator.onOwnerConnectionChanged(
                            new StudyRoomOwnerConnectionChangedEvent(200L, ownerB, false, offlineB.generation())
                    )
            );

            // Owner A의 DB 트랜잭션이 아직 끝나지 않은 상태에서 Owner B 이벤트와 Owner A 이벤트 모두 즉시 완료되어야 한다.
            ownerBEventTask.get(2, TimeUnit.SECONDS);
            ownerAEventTask.get(2, TimeUnit.SECONDS);
            assertThat(coordinator.hasPending(200L)).isTrue();
            assertThat(ownerADbTask.isDone()).isFalse();

            releaseOwnerALock.countDown();
            ownerADbTask.get(2, TimeUnit.SECONDS);
        } finally {
            releaseOwnerALock.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("POST-04: Owner A의 오프라인 DB 정리 중 GraceCoordinator.reconcileUnscheduled가 Owner B 이벤트를 블로킹하지 않는다")
    void graceCoordinator_reconcileAndOwnerBEventNotBlocked_whenOwnerAMemberStateHeldByOfflinePauseTx() throws Exception {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        AtomicBoolean failFirstSchedule = new AtomicBoolean(true);
        when(scheduler.schedule(any(Runnable.class), any(Instant.class))).thenAnswer(inv -> {
            if (failFirstSchedule.compareAndSet(true, false)) {
                throw new RuntimeException("transient scheduler failure");
            }
            return mock(ScheduledFuture.class);
        });

        StudyRoomOwnerOfflineGraceCoordinator coordinator =
                new StudyRoomOwnerOfflineGraceCoordinator(registry, txService, scheduler, FIXED_CLOCK, 30, 2);

        UUID ownerA = UUID.randomUUID();
        UUID ownerB = UUID.randomUUID();

        registry.connected("session-a1", ownerA);
        var offlineA = registry.disconnected("session-a1").orElseThrow();
        registry.connected("session-b1", ownerB);
        var offlineB = registry.disconnected("session-b1").orElseThrow();

        // Owner A의 미예약 복구 항목 생성 (#22 정책)
        coordinator.onOwnerConnectionChanged(
                new StudyRoomOwnerConnectionChangedEvent(100L, ownerA, false, offlineA.generation())
        );
        assertThat(coordinator.hasUnscheduledPending(100L)).isTrue();

        CountDownLatch ownerALockHeld = new CountDownLatch(1);
        CountDownLatch releaseOwnerALock = new CountDownLatch(1);
        CountDownLatch reconcileDone = new CountDownLatch(1);
        AtomicReference<Thread> reconcileThreadRef = new AtomicReference<>();

        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            Future<?> ownerAOfflineTx = pool.submit(() -> registry.runIfStillOffline(ownerA, offlineA.generation(), () -> {
                ownerALockHeld.countDown();
                awaitQuietly(releaseOwnerALock);
            }));
            assertThat(ownerALockHeld.await(3, TimeUnit.SECONDS)).isTrue();

            Future<?> reconcileTask = pool.submit(() -> {
                reconcileThreadRef.set(Thread.currentThread());
                try {
                    coordinator.reconcileUnscheduled();
                } finally {
                    reconcileDone.countDown();
                }
            });

            waitUntilFinishedOrBlocked(reconcileThreadRef, reconcileDone);

            Future<?> ownerBEventTask = pool.submit(() ->
                    coordinator.onOwnerConnectionChanged(
                            new StudyRoomOwnerConnectionChangedEvent(200L, ownerB, false, offlineB.generation())
                    )
            );

            ownerBEventTask.get(2, TimeUnit.SECONDS);
            reconcileTask.get(2, TimeUnit.SECONDS);
            assertThat(coordinator.hasPending(200L)).isTrue();
            assertThat(coordinator.hasUnscheduledPending(100L)).isFalse();
            assertThat(coordinator.hasPending(100L)).isTrue();
            assertThat(ownerAOfflineTx.isDone()).isFalse();

            releaseOwnerALock.countDown();
            ownerAOfflineTx.get(2, TimeUnit.SECONDS);
        } finally {
            releaseOwnerALock.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("POST-04: Owner A의 MemberState 락 점유 중 LookupRetryCoordinator가 Owner B 이벤트를 블로킹하지 않는다")
    void lookupRetryCoordinator_ownerBNotBlocked_whenOwnerAMemberStateHeldBySlowDbTx() throws Exception {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomMemberRepository roomMemberRepository = mock(StudyRoomMemberRepository.class);
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        when(scheduler.schedule(any(Runnable.class), any(Instant.class)))
                .thenAnswer(inv -> mock(ScheduledFuture.class));

        StudyRoomOwnerLookupRetryCoordinator coordinator =
                new StudyRoomOwnerLookupRetryCoordinator(
                        registry, roomMemberRepository, txService, scheduler, FIXED_CLOCK, 30, 2
                );

        UUID ownerA = UUID.randomUUID();
        UUID ownerB = UUID.randomUUID();

        registry.connected("session-a1", ownerA);
        registry.connected("session-b1", ownerB);
        var offlineB = registry.disconnected("session-b1").orElseThrow();

        CountDownLatch ownerALockHeld = new CountDownLatch(1);
        CountDownLatch releaseOwnerALock = new CountDownLatch(1);
        CountDownLatch thread2Done = new CountDownLatch(1);
        AtomicReference<Thread> thread2Ref = new AtomicReference<>();

        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            Future<?> ownerADbTask = pool.submit(() -> registry.runIfOnline(ownerA, () -> {
                ownerALockHeld.countDown();
                awaitQuietly(releaseOwnerALock);
            }));
            assertThat(ownerALockHeld.await(3, TimeUnit.SECONDS)).isTrue();

            Future<?> ownerAEventTask = pool.submit(() -> {
                thread2Ref.set(Thread.currentThread());
                try {
                    coordinator.onLookupFailed(new StudyRoomOwnerLookupFailedEvent(ownerA, 1L, NOW));
                } finally {
                    thread2Done.countDown();
                }
            });

            waitUntilFinishedOrBlocked(thread2Ref, thread2Done);

            Future<?> ownerBEventTask = pool.submit(() ->
                    coordinator.onLookupFailed(
                            new StudyRoomOwnerLookupFailedEvent(ownerB, offlineB.generation(), NOW)
                    )
            );

            ownerBEventTask.get(2, TimeUnit.SECONDS);
            ownerAEventTask.get(2, TimeUnit.SECONDS);
            assertThat(coordinator.hasPending(ownerB)).isTrue();
            assertThat(ownerADbTask.isDone()).isFalse();

            releaseOwnerALock.countDown();
            ownerADbTask.get(2, TimeUnit.SECONDS);
        } finally {
            releaseOwnerALock.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("POST-04: Owner A의 오프라인 DB 정리 중 LookupRetryCoordinator.reconcileUnscheduled가 Owner B를 블로킹하지 않는다")
    void lookupRetryCoordinator_reconcileAndOwnerBNotBlocked_whenOwnerAMemberStateHeldByOfflinePauseTx() throws Exception {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomMemberRepository roomMemberRepository = mock(StudyRoomMemberRepository.class);
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        AtomicBoolean failFirstSchedule = new AtomicBoolean(true);
        when(scheduler.schedule(any(Runnable.class), any(Instant.class))).thenAnswer(inv -> {
            if (failFirstSchedule.compareAndSet(true, false)) {
                throw new RuntimeException("transient scheduler failure");
            }
            return mock(ScheduledFuture.class);
        });

        StudyRoomOwnerLookupRetryCoordinator coordinator =
                new StudyRoomOwnerLookupRetryCoordinator(
                        registry, roomMemberRepository, txService, scheduler, FIXED_CLOCK, 30, 2
                );

        UUID ownerA = UUID.randomUUID();
        UUID ownerB = UUID.randomUUID();

        registry.connected("session-a1", ownerA);
        var offlineA = registry.disconnected("session-a1").orElseThrow();
        registry.connected("session-b1", ownerB);
        var offlineB = registry.disconnected("session-b1").orElseThrow();

        coordinator.onLookupFailed(new StudyRoomOwnerLookupFailedEvent(ownerA, offlineA.generation(), NOW));
        assertThat(coordinator.hasUnscheduledPending(ownerA)).isTrue();

        CountDownLatch ownerALockHeld = new CountDownLatch(1);
        CountDownLatch releaseOwnerALock = new CountDownLatch(1);
        CountDownLatch reconcileDone = new CountDownLatch(1);
        AtomicReference<Thread> reconcileThreadRef = new AtomicReference<>();

        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            Future<?> ownerAOfflineTx = pool.submit(() -> registry.runIfStillOffline(ownerA, offlineA.generation(), () -> {
                ownerALockHeld.countDown();
                awaitQuietly(releaseOwnerALock);
            }));
            assertThat(ownerALockHeld.await(3, TimeUnit.SECONDS)).isTrue();

            Future<?> reconcileTask = pool.submit(() -> {
                reconcileThreadRef.set(Thread.currentThread());
                try {
                    coordinator.reconcileUnscheduled();
                } finally {
                    reconcileDone.countDown();
                }
            });

            waitUntilFinishedOrBlocked(reconcileThreadRef, reconcileDone);

            Future<?> ownerBEventTask = pool.submit(() ->
                    coordinator.onLookupFailed(
                            new StudyRoomOwnerLookupFailedEvent(ownerB, offlineB.generation(), NOW)
                    )
            );

            ownerBEventTask.get(2, TimeUnit.SECONDS);
            reconcileTask.get(2, TimeUnit.SECONDS);
            assertThat(coordinator.hasPending(ownerB)).isTrue();
            assertThat(coordinator.hasUnscheduledPending(ownerA)).isFalse();
            assertThat(coordinator.hasPending(ownerA)).isTrue();
            assertThat(ownerAOfflineTx.isDone()).isFalse();

            releaseOwnerALock.countDown();
            ownerAOfflineTx.get(2, TimeUnit.SECONDS);
        } finally {
            releaseOwnerALock.countDown();
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("POST-04: Registry 읽기는 lock-free로 즉시 반환하되 같은 회원의 재접속 직렬화는 유지된다")
    void registry_lockFreeReadsDoNotBlock_whileSameOwnerMutationsRemainSerialized() throws Exception {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        UUID ownerA = UUID.randomUUID();

        registry.connected("session-a1", ownerA);
        var offlineA = registry.disconnected("session-a1").orElseThrow();

        CountDownLatch ownerALockHeld = new CountDownLatch(1);
        CountDownLatch releaseOwnerALock = new CountDownLatch(1);
        CountDownLatch reconnectStarted = new CountDownLatch(1);
        AtomicReference<Thread> reconnectThreadRef = new AtomicReference<>();

        ExecutorService pool = Executors.newFixedThreadPool(3);
        try {
            Future<Boolean> offlineTx = pool.submit(() -> registry.runIfStillOffline(ownerA, offlineA.generation(), () -> {
                ownerALockHeld.countDown();
                awaitQuietly(releaseOwnerALock);
            }));
            assertThat(ownerALockHeld.await(3, TimeUnit.SECONDS)).isTrue();

            // 1. 읽기 메서드(isCurrent, snapshot, connectionCount, isOnline)는 MemberState 락 없이 즉시 반환
            Future<StudyRoomOwnerConnectionRegistry.ConnectionSnapshot> readTask = pool.submit(() -> {
                assertThat(registry.isCurrent(offlineA)).isTrue();
                assertThat(registry.connectionCount(ownerA)).isZero();
                assertThat(registry.isOnline(ownerA)).isFalse();
                return registry.snapshot(ownerA);
            });
            var snap = readTask.get(2, TimeUnit.SECONDS);
            assertThat(snap.online()).isFalse();
            assertThat(snap.connectionCount()).isZero();
            assertThat(snap.generation()).isEqualTo(offlineA.generation());

            // 2. 같은 회원의 상태 변경(connected)은 여전히 MemberState 락으로 직렬화되어 대기해야 함
            Future<StudyRoomOwnerConnectionRegistry.Transition> reconnectTask = pool.submit(() -> {
                reconnectThreadRef.set(Thread.currentThread());
                reconnectStarted.countDown();
                return registry.connected("session-a2", ownerA).orElseThrow();
            });
            assertThat(reconnectStarted.await(3, TimeUnit.SECONDS)).isTrue();
            waitUntilBlocked(reconnectThreadRef);
            assertThat(reconnectTask.isDone()).isFalse();

            // 3. 오프라인 DB 트랜잭션 종료 후 재접속 완료 및 최신 스냅샷 반영 확인
            releaseOwnerALock.countDown();
            assertThat(offlineTx.get(2, TimeUnit.SECONDS)).isTrue();
            var onlineAgain = reconnectTask.get(2, TimeUnit.SECONDS);

            assertThat(onlineAgain.online()).isTrue();
            assertThat(onlineAgain.generation()).isEqualTo(offlineA.generation() + 1);
            assertThat(registry.isCurrent(offlineA)).isFalse();
            assertThat(registry.isCurrent(onlineAgain)).isTrue();
            assertThat(registry.snapshot(ownerA).connectionCount()).isEqualTo(1);
        } finally {
            releaseOwnerALock.countDown();
            pool.shutdownNow();
        }
    }

    private static void waitUntilFinishedOrBlocked(
            AtomicReference<Thread> threadRef,
            CountDownLatch doneLatch
    ) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (System.nanoTime() < deadline) {
            if (doneLatch.getCount() == 0) {
                return;
            }
            Thread t = threadRef.get();
            if (t != null && t.getState() == Thread.State.BLOCKED) {
                return;
            }
            Thread.sleep(5);
        }
    }

    private static void waitUntilBlocked(AtomicReference<Thread> threadRef) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        while (System.nanoTime() < deadline) {
            Thread t = threadRef.get();
            if (t != null && t.getState() == Thread.State.BLOCKED) {
                return;
            }
            Thread.sleep(5);
        }
        throw new AssertionError("Expected thread to enter BLOCKED state");
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
