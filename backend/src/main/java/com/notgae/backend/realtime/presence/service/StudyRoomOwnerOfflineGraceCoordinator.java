package com.notgae.backend.realtime.presence.service;

import com.notgae.backend.realtime.event.StudyRoomOwnerConnectionChangedEvent;
import com.notgae.backend.studyroom.service.StudyRoomOwnerOfflineTxService;

import jakarta.annotation.PreDestroy;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;

@Slf4j
@Component
@ConditionalOnProperty(
        prefix = "notgae.playlist.owner-offline",
        name = "enabled",
        havingValue = "true"
)
public class StudyRoomOwnerOfflineGraceCoordinator {

    private final StudyRoomOwnerConnectionRegistry registry;
    private final StudyRoomOwnerOfflineTxService txService;
    private final TaskScheduler taskScheduler;
    private final Clock clock;

    private final Duration gracePeriod;
    private final Duration retryDelay;

    private static final int FAILURE_LOG_SUMMARY_INTERVAL = 30;

    // roomId -> 예약/미예약 유예 작업
    // 접근은 Coordinator의 synchronized 블록 안에서만 수행
    private final Map<Long, Pending> pending = new HashMap<>();
    private boolean shuttingDown = false;
    private boolean scheduling = false;

    public StudyRoomOwnerOfflineGraceCoordinator(
            StudyRoomOwnerConnectionRegistry registry,
            StudyRoomOwnerOfflineTxService txService,

            @Qualifier("ownerOfflineGraceTaskScheduler")
            TaskScheduler taskScheduler,

            Clock clock,

            @Value("${notgae.playlist.owner-offline.grace-seconds:30}")
            long graceSeconds,

            @Value("${notgae.playlist.owner-offline.retry-seconds:2}")
            long retrySeconds
    ) {
        if (graceSeconds <= 0 || retrySeconds <= 0) {
            throw new IllegalArgumentException(
                    "유예 및 재시도 시간은 1초 이상이어야 합니다."
            );
        }

        this.registry = registry;
        this.txService = txService;
        this.taskScheduler = taskScheduler;
        this.clock = clock;

        this.gracePeriod = Duration.ofSeconds(graceSeconds);
        this.retryDelay = Duration.ofSeconds(retrySeconds);
    }

    // =========================================
    // 1. 방장 연결 상태 변경
    // =========================================

    @EventListener
    public synchronized void onOwnerConnectionChanged(
            StudyRoomOwnerConnectionChangedEvent event
    ) {
        if (shuttingDown) {
            return;
        }

        if (event.online()) {
            cancelPending(event);
            return;
        }

        // 이미 재접속한 상태라면
        // 오래된 OFFLINE 이벤트 무시
        if (!isCurrentOffline(event)) {
            return;
        }

        Pending existing = pending.get(event.roomId());

        // 같은 세대 또는 더 최신 세대 예약이 존재
        if (existing != null
                && existing.event().generation() >= event.generation()) {
            return;
        }

        if (existing != null) {
            cancelFuture(existing);
            pending.remove(event.roomId());
        }

        schedule(event, gracePeriod);
    }

    // =========================================
    // 2. 재접속 시 유예 취소
    // =========================================

    private void cancelPending(
            StudyRoomOwnerConnectionChangedEvent event
    ) {

        Pending existing = pending.get(event.roomId());

        if (existing == null) {
            return;
        }

        // 늦게 들어온 예전 ONLINE 이벤트가
        // 새로운 OFFLINE 예약을 취소하면 안 됨
        if (event.generation() < existing.event().generation()) {
            return;
        }

        pending.remove(event.roomId());

        cancelFuture(existing);

        log.debug(
                "Owner offline grace cancelled: roomId={}, generation={}",
                event.roomId(),
                existing.event().generation()
        );
    }

    // =========================================
    // 3. 유예 작업 예약
    //
    // Coordinator monitor를 잡은 상태에서 호출
    // =========================================

    private void schedule(
            StudyRoomOwnerConnectionChangedEvent event,
            Duration delay
    ) {
        scheduleAt(event, clock.instant().plus(delay), 0);
    }

    private void scheduleAt(
            StudyRoomOwnerConnectionChangedEvent event,
            Instant executeAt,
            int previousFailures
    ) {
        if (shuttingDown) {
            pending.remove(event.roomId());
            return;
        }

        Object token = new Object();
        Pending placeholder = new Pending(token, event, executeAt, null, previousFailures);
        pending.put(event.roomId(), placeholder);

        boolean previousScheduling = scheduling;
        scheduling = true;
        try {

            ScheduledFuture<?> future =
                    taskScheduler.schedule(
                            () -> onGraceExpired(event, token, previousFailures),
                            executeAt
                    );

            if (pending.get(event.roomId()) != placeholder) {
                return;
            }

            if (future == null) {
                int failures = previousFailures + 1;
                retainUnscheduledLocked(event, executeAt, placeholder, failures);
                logSchedulingFailure(event, failures, null);
                return;
            }

            pending.put(
                    event.roomId(),
                    new Pending(
                            token,
                            event,
                            executeAt,
                            future,
                            previousFailures
                    )
            );

            if (previousFailures > 0) {
                log.info(
                        "Owner offline grace scheduling recovered after {} failures: roomId={}, generation={}",
                        previousFailures,
                        event.roomId(),
                        event.generation()
                );
            } else {
                log.debug(
                        "Owner offline grace scheduled: roomId={}, generation={}, executeAt={}",
                        event.roomId(),
                        event.generation(),
                        executeAt
                );
            }

        } catch (RuntimeException ex) {
            int failures = previousFailures + 1;
            retainUnscheduledLocked(event, executeAt, placeholder, failures);
            logSchedulingFailure(event, failures, ex);
        } finally {
            scheduling = previousScheduling;
        }
    }

    private void logSchedulingFailure(
            StudyRoomOwnerConnectionChangedEvent event,
            int failures,
            RuntimeException ex
    ) {
        if (failures == 1) {
            if (ex == null) {
                log.error(
                        "Owner offline task was not scheduled: roomId={}, generation={}",
                        event.roomId(),
                        event.generation()
                );
            } else {
                log.error(
                        "Owner offline scheduling failed: roomId={}, generation={}",
                        event.roomId(),
                        event.generation(),
                        ex
                );
            }
        } else if (failures % FAILURE_LOG_SUMMARY_INTERVAL == 0) {
            log.warn(
                    "Owner offline scheduling still failing (attempts={}): roomId={}, generation={}, cause={}",
                    failures,
                    event.roomId(),
                    event.generation(),
                    ex == null ? "null ScheduledFuture" : ex.getMessage()
            );
        } else {
            log.debug(
                    "Owner offline scheduling retry failed (attempts={}): roomId={}, generation={}",
                    failures,
                    event.roomId(),
                    event.generation()
            );
        }
    }

    private void retainUnscheduledLocked(
            StudyRoomOwnerConnectionChangedEvent event,
            Instant executeAt,
            Pending expectedPlaceholder,
            int failureCount
    ) {
        if (expectedPlaceholder != null && pending.get(event.roomId()) != expectedPlaceholder) {
            return;
        }
        if (shuttingDown || !isCurrentOffline(event)) {
            pending.remove(event.roomId());
            return;
        }
        pending.put(
                event.roomId(),
                new Pending(
                        expectedPlaceholder != null ? expectedPlaceholder.token() : new Object(),
                        event,
                        executeAt,
                        null,
                        failureCount
                )
        );
    }

    // =========================================
    // 4. 유예 만료 실행
    // =========================================

    private void onGraceExpired(
            StudyRoomOwnerConnectionChangedEvent event,
            Object token,
            int previousFailures
    ) {

        // 실행 예정 작업이 여전히 유효한지 확인
        synchronized (this) {

            Pending current = pending.get(event.roomId());

            if (current == null
                    || current.token() != token
                    || current.event().generation() != event.generation()
                    || !current.event().ownerId().equals(event.ownerId())) {
                return;
            }

            // 실제 DB 작업 중에는 Coordinator 락을 보유하지 않음
            pending.remove(event.roomId());
        }

        try {

            // Registry에서는 OFFLINE 확인부터
            // DB 트랜잭션 완료까지 동일한 락 사용
            boolean executed = registry.runIfStillOffline(
                    event.ownerId(),
                    event.generation(),
                    () -> {
                        boolean changed =
                                txService.pauseForOwnerOffline(
                                        event.roomId(),
                                        event.ownerId()
                                );

                        if (changed) {
                            log.info(
                                    "Owner offline playback paused: roomId={}, ownerId={}",
                                    event.roomId(),
                                    event.ownerId()
                            );
                        }
                    }
            );

            if (previousFailures > 0) {
                log.info(
                        "Owner offline pause recovered after {} failures: roomId={}, generation={}",
                        previousFailures,
                        event.roomId(),
                        event.generation()
                );
            }

            if (!executed) {
                log.debug(
                        "Owner returned before offline pause: roomId={}, generation={}",
                        event.roomId(),
                        event.generation()
                );
            }

        } catch (RuntimeException ex) {
            int failures = previousFailures + 1;
            if (failures == 1) {
                log.error(
                        "Owner offline pause failed: roomId={}, generation={}",
                        event.roomId(),
                        event.generation(),
                        ex
                );
            } else if (failures % FAILURE_LOG_SUMMARY_INTERVAL == 0) {
                log.warn(
                        "Owner offline pause still failing (attempts={}): roomId={}, generation={}, cause={}",
                        failures,
                        event.roomId(),
                        event.generation(),
                        ex.getMessage()
                );
            } else {
                log.debug(
                        "Owner offline pause retry failed (attempts={}): roomId={}, generation={}",
                        failures,
                        event.roomId(),
                        event.generation()
                );
            }

            // DB 장애 시 방장이 여전히 오프라인이라면 재시도
            synchronized (this) {

                if (!shuttingDown
                        && !pending.containsKey(event.roomId())
                        && isCurrentOffline(event)) {

                    if (scheduling) {
                        retainUnscheduledLocked(event, clock.instant().plus(retryDelay), null, failures);
                    } else {
                        scheduleAt(event, clock.instant().plus(retryDelay), failures);
                    }
                }
            }
        }
    }

    public synchronized void reconcileUnscheduled() {
        if (shuttingDown || pending.isEmpty()) {
            return;
        }

        Instant now = clock.instant();
        for (Map.Entry<Long, Pending> entry : List.copyOf(pending.entrySet())) {
            Long roomId = entry.getKey();
            Pending current = entry.getValue();

            if (!isCurrentOffline(current.event())) {
                pending.remove(roomId);
                cancelFuture(current);
                continue;
            }

            if (current.future() != null) {
                continue;
            }

            Instant target = current.executeAt().isBefore(now)
                    ? now
                    : current.executeAt();

            scheduleAt(current.event(), target, current.failureCount());
        }
    }

    @PreDestroy
    public synchronized void shutdown() {
        shuttingDown = true;
        for (Pending p : pending.values()) {
            cancelFuture(p);
        }
        pending.clear();
    }

    private void cancelFuture(Pending p) {
        if (p.future() != null) {
            p.future().cancel(false);
        }
    }

    private boolean isCurrentOffline(
            StudyRoomOwnerConnectionChangedEvent event
    ) {

        return registry.isCurrent(
                new StudyRoomOwnerConnectionRegistry.Transition(
                        event.ownerId(),
                        false,
                        event.generation()
                )
        );
    }

    public synchronized boolean hasPending(Long roomId) {
        return pending.containsKey(roomId);
    }

    public synchronized boolean hasUnscheduledPending(Long roomId) {
        Pending p = pending.get(roomId);
        return p != null && p.future() == null;
    }

    private record Pending(
            Object token,
            StudyRoomOwnerConnectionChangedEvent event,
            Instant executeAt,
            ScheduledFuture<?> future,
            int failureCount
    ) {}
}