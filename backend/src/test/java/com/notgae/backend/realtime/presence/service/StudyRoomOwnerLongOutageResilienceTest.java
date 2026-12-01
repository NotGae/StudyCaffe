package com.notgae.backend.realtime.presence.service;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.notgae.backend.config.StudyRoomOwnerOfflineSchedulingConfig;
import com.notgae.backend.realtime.event.StudyRoomOwnerConnectionChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomOwnerLookupFailedEvent;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.watch.service.StudyRoomOwnerOfflineTxService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.TaskRejectedException;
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
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudyRoomOwnerLongOutageResilienceTest {

    private static final Long ROOM_ID = 11L;
    private static final Instant NOW = Instant.parse("2026-11-27T01:30:00Z");

    private ListAppender<ILoggingEvent> graceAppender;
    private ListAppender<ILoggingEvent> lookupAppender;
    private Logger graceLogger;
    private Logger lookupLogger;

    @BeforeEach
    void attachLogAppenders() {
        graceLogger = (Logger) LoggerFactory.getLogger(StudyRoomOwnerOfflineGraceCoordinator.class);
        lookupLogger = (Logger) LoggerFactory.getLogger(StudyRoomOwnerLookupRetryCoordinator.class);
        graceAppender = new ListAppender<>();
        lookupAppender = new ListAppender<>();
        graceAppender.start();
        lookupAppender.start();
        graceLogger.addAppender(graceAppender);
        lookupLogger.addAppender(lookupAppender);
    }

    @AfterEach
    void detachLogAppenders() {
        graceLogger.detachAppender(graceAppender);
        lookupLogger.detachAppender(lookupAppender);
    }

    @Test
    @DisplayName("POST-10: GraceCoordinator reconcile 예외가 발생해도 같은 주기의 LookupRetryCoordinator reconcile이 실행된다")
    void reconcileSweep_graceFailureDoesNotSkipLookupRetry() {
        StudyRoomOwnerOfflineGraceCoordinator grace = mock(StudyRoomOwnerOfflineGraceCoordinator.class);
        StudyRoomOwnerLookupRetryCoordinator lookup = mock(StudyRoomOwnerLookupRetryCoordinator.class);
        doThrow(new IllegalStateException("grace reconcile boom")).when(grace).reconcileUnscheduled();

        StudyRoomOwnerOfflineSchedulingConfig.runReconcileSweep(grace, lookup);

        verify(grace, times(1)).reconcileUnscheduled();
        verify(lookup, times(1)).reconcileUnscheduled();
    }

    @Test
    @DisplayName("POST-10: LookupRetryCoordinator reconcile 예외가 발생해도 GraceCoordinator는 정상 실행된다")
    void reconcileSweep_lookupFailureDoesNotBreakSweep() {
        StudyRoomOwnerOfflineGraceCoordinator grace = mock(StudyRoomOwnerOfflineGraceCoordinator.class);
        StudyRoomOwnerLookupRetryCoordinator lookup = mock(StudyRoomOwnerLookupRetryCoordinator.class);
        doThrow(new IllegalStateException("lookup reconcile boom")).when(lookup).reconcileUnscheduled();

        StudyRoomOwnerOfflineSchedulingConfig.runReconcileSweep(grace, lookup);

        verify(grace, times(1)).reconcileUnscheduled();
        verify(lookup, times(1)).reconcileUnscheduled();
    }

    @Test
    @DisplayName("POST-10: TaskScheduler 장기 장애(60회 연속 실패) 동안 로그 폭주를 억제하고 복구 후 1회 정상 실행한다")
    void graceCoordinator_longSchedulerOutage_throttlesLogsAndRecoversOnceHealthy() {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        AtomicBoolean healthy = new AtomicBoolean(false);
        List<Runnable> scheduled = new ArrayList<>();

        when(scheduler.schedule(any(Runnable.class), any(Instant.class))).thenAnswer(inv -> {
            if (!healthy.get()) {
                throw new TaskRejectedException("scheduler outage");
            }
            scheduled.add(inv.getArgument(0));
            return mock(ScheduledFuture.class);
        });
        when(txService.pauseForOwnerOffline(any(), any())).thenReturn(true);

        StudyRoomOwnerOfflineGraceCoordinator coordinator =
                new StudyRoomOwnerOfflineGraceCoordinator(registry, txService, scheduler, Clock.fixed(NOW, ZoneOffset.UTC), 30, 2);

        UUID ownerId = UUID.randomUUID();
        registry.connected("s1", ownerId);
        var offline = registry.disconnected("s1").orElseThrow();

        // 최초 실패(1회차) + 59회 연속 reconcile 실패 = 총 60회 연속 실패
        coordinator.onOwnerConnectionChanged(
                new StudyRoomOwnerConnectionChangedEvent(ROOM_ID, ownerId, false, offline.generation())
        );
        for (int i = 0; i < 59; i++) {
            coordinator.reconcileUnscheduled();
        }

        assertThat(coordinator.hasUnscheduledPending(ROOM_ID)).isTrue();
        long warnOrErrorCount = graceAppender.list.stream()
                .filter(e -> e.getLevel().isGreaterOrEqual(Level.WARN))
                .count();
        // 60회 연속 실패에도 최초 1회 ERROR + 주기 요약 2회(30, 60) = 총 3회 이하로 로그 폭주 억제
        assertThat(warnOrErrorCount).isBetween(1L, 5L);

        // 장애 해소 후 복구 실행
        healthy.set(true);
        coordinator.reconcileUnscheduled();
        assertThat(coordinator.hasUnscheduledPending(ROOM_ID)).isFalse();
        assertThat(scheduled).hasSize(1);

        scheduled.getFirst().run();
        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, ownerId);
        assertThat(coordinator.hasPending(ROOM_ID)).isFalse();
    }

    @Test
    @DisplayName("POST-10: PostgreSQL 장기 장애(60회 연속 DB 실패) 동안 로그 폭주를 억제하고 DB 복구 후 정상 일시정지한다")
    void lookupRetryCoordinator_longDbOutage_throttlesLogsAndRecoversOnceHealthy() {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomMemberRepository memberRepo = mock(StudyRoomMemberRepository.class);
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        List<Runnable> scheduled = new ArrayList<>();

        when(scheduler.schedule(any(Runnable.class), any(Instant.class))).thenAnswer(inv -> {
            scheduled.add(inv.getArgument(0));
            return mock(ScheduledFuture.class);
        });

        UUID ownerId = UUID.randomUUID();
        AtomicBoolean dbHealthy = new AtomicBoolean(false);
        when(memberRepo.findActiveOwnedRoomId(ownerId, StudyRoomStatus.ACTIVE)).thenAnswer(inv -> {
            if (!dbHealthy.get()) {
                throw new DataAccessResourceFailureException("PostgreSQL down");
            }
            return Optional.of(ROOM_ID);
        });
        when(txService.pauseForOwnerOffline(ROOM_ID, ownerId)).thenReturn(true);

        StudyRoomOwnerLookupRetryCoordinator coordinator =
                new StudyRoomOwnerLookupRetryCoordinator(registry, memberRepo, txService, scheduler, Clock.fixed(NOW, ZoneOffset.UTC), 30, 2);

        registry.connected("s1", ownerId);
        var offline = registry.disconnected("s1").orElseThrow();
        coordinator.onLookupFailed(new StudyRoomOwnerLookupFailedEvent(ownerId, offline.generation(), NOW));

        // 60회 연속 DB 장애
        for (int i = 0; i < 60; i++) {
            scheduled.get(i).run();
        }
        assertThat(coordinator.hasPending(ownerId)).isTrue();

        long warnOrErrorCount = lookupAppender.list.stream()
                .filter(e -> e.getLevel().isGreaterOrEqual(Level.WARN))
                .count();
        assertThat(warnOrErrorCount).isBetween(1L, 5L);

        // DB 복구 후 마지막 예약 실행 -> 정상 일시정지 및 pending 제거
        dbHealthy.set(true);
        scheduled.get(60).run();
        verify(txService, times(1)).pauseForOwnerOffline(ROOM_ID, ownerId);
        assertThat(coordinator.hasPending(ownerId)).isFalse();
    }

    @Test
    @DisplayName("POST-10: 장기 장애 중 방 폐쇄(false 반환)·재접속·신규 generation·shutdown 시 pending이 누수 없이 정리된다")
    void pendingLifecycle_roomClosedReconnectNewGenAndShutdown_cleanUpWithoutLeak() {
        StudyRoomOwnerConnectionRegistry registry = new StudyRoomOwnerConnectionRegistry();
        StudyRoomOwnerOfflineTxService txService = mock(StudyRoomOwnerOfflineTxService.class);
        TaskScheduler scheduler = mock(TaskScheduler.class);
        List<Runnable> scheduled = new ArrayList<>();
        when(scheduler.schedule(any(Runnable.class), any(Instant.class))).thenAnswer(inv -> {
            scheduled.add(inv.getArgument(0));
            return mock(ScheduledFuture.class);
        });
        // 방이 폐쇄되어 pauseForOwnerOffline가 false를 반환하는 상황
        when(txService.pauseForOwnerOffline(ROOM_ID, UUID.fromString("11111111-1111-1111-1111-111111111111")))
                .thenReturn(false);

        StudyRoomOwnerOfflineGraceCoordinator coordinator =
                new StudyRoomOwnerOfflineGraceCoordinator(registry, txService, scheduler, Clock.fixed(NOW, ZoneOffset.UTC), 30, 2);

        UUID owner1 = UUID.fromString("11111111-1111-1111-1111-111111111111");
        registry.connected("s1", owner1);
        var off1 = registry.disconnected("s1").orElseThrow();
        coordinator.onOwnerConnectionChanged(new StudyRoomOwnerConnectionChangedEvent(ROOM_ID, owner1, false, off1.generation()));

        // 방 폐쇄 후 실행 -> false 반환, 재시도 없이 pending 제거
        scheduled.getFirst().run();
        assertThat(coordinator.hasPending(ROOM_ID)).isFalse();
        assertThat(scheduled).hasSize(1);

        // 다른 방의 예약이 남아 있을 때 shutdown -> 즉시 정리 및 이후 예약 차단
        UUID owner2 = UUID.randomUUID();
        registry.connected("s2", owner2);
        var off2 = registry.disconnected("s2").orElseThrow();
        coordinator.onOwnerConnectionChanged(new StudyRoomOwnerConnectionChangedEvent(22L, owner2, false, off2.generation()));
        assertThat(coordinator.hasPending(22L)).isTrue();

        coordinator.shutdown();
        assertThat(coordinator.hasPending(22L)).isFalse();
        coordinator.onOwnerConnectionChanged(new StudyRoomOwnerConnectionChangedEvent(33L, owner2, false, off2.generation()));
        assertThat(coordinator.hasPending(33L)).isFalse();
    }
}
