package com.notgae.backend.realtime.presence.service;

import com.notgae.backend.realtime.event.StudyRoomOwnerConnectionChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomOwnerLookupFailedEvent;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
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
import java.util.UUID;
import java.util.concurrent.ScheduledFuture;

@Slf4j
@Component
@ConditionalOnProperty(
        prefix = "notgae.playlist.owner-offline",
        name = "enabled",
        havingValue = "true"
)
public class StudyRoomOwnerLookupRetryCoordinator {

    private final StudyRoomOwnerConnectionRegistry registry;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final StudyRoomOwnerOfflineTxService txService;
    private final TaskScheduler taskScheduler;
    private final Clock clock;
    private final Duration gracePeriod;
    private final Duration retryDelay;

    private static final int FAILURE_LOG_SUMMARY_INTERVAL = 30;

    // ownerId -> 예약/미예약 복구 작업 (synchronized로 보호)
    private final Map<UUID, Pending> pending = new HashMap<>();
    private boolean shuttingDown = false;
    private boolean scheduling = false;

    public StudyRoomOwnerLookupRetryCoordinator(
            StudyRoomOwnerConnectionRegistry registry,
            StudyRoomMemberRepository roomMemberRepository,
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
                    "유예 시간과 재시도 시간은 1초 이상이어야 합니다."
            );
        }

        this.registry = registry;
        this.roomMemberRepository = roomMemberRepository;
        this.txService = txService;
        this.taskScheduler = taskScheduler;
        this.clock = clock;
        this.gracePeriod = Duration.ofSeconds(graceSeconds);
        this.retryDelay = Duration.ofSeconds(retrySeconds);
    }

    @EventListener
    public synchronized void onLookupFailed(
            StudyRoomOwnerLookupFailedEvent event
    ) {
        if (shuttingDown || !isCurrentOffline(event)) {
            return;
        }

        Pending existing = pending.get(event.ownerId());
        if (existing != null
                && existing.event().generation() >= event.generation()) {
            return;
        }

        if (existing != null) {
            cancelFuture(existing);
            pending.remove(event.ownerId());
        }

        scheduleLocked(
                event,
                event.disconnectedAt().plus(gracePeriod),
                0
        );
    }

    @EventListener
    public synchronized void onOwnerConnectionChanged(
            StudyRoomOwnerConnectionChangedEvent event
    ) {
        if (!event.online()) {
            return;
        }

        Pending existing = pending.get(event.ownerId());
        if (existing == null
                || event.generation() < existing.event().generation()) {
            return;
        }

        pending.remove(event.ownerId());
        cancelFuture(existing);
    }

    private boolean isCurrentOffline(
            StudyRoomOwnerLookupFailedEvent event
    ) {
        return registry.isCurrent(
                new StudyRoomOwnerConnectionRegistry.Transition(
                        event.ownerId(),
                        false,
                        event.generation()
                )
        );
    }

    private void scheduleLocked(
            StudyRoomOwnerLookupFailedEvent event,
            Instant executeAt,
            int previousFailures
    ) {
        if (shuttingDown) {
            pending.remove(event.ownerId());
            return;
        }

        Object token = new Object();
        Pending placeholder = new Pending(token, event, executeAt, null, previousFailures);
        pending.put(event.ownerId(), placeholder);

        boolean previousScheduling = scheduling;
        scheduling = true;
        try {
            ScheduledFuture<?> future = taskScheduler.schedule(
                    () -> execute(event, token, previousFailures),
                    executeAt
            );

            if (pending.get(event.ownerId()) != placeholder) {
                return;
            }

            if (future == null) {
                throw new IllegalStateException(
                        "방장 오프라인 복구 작업을 예약하지 못했습니다."
                );
            }

            pending.put(
                    event.ownerId(),
                    new Pending(token, event, executeAt, future, previousFailures)
            );
            if (previousFailures > 0) {
                log.info(
                        "Owner lookup recovery scheduling recovered after {} failures: ownerId={}, generation={}",
                        previousFailures,
                        event.ownerId(),
                        event.generation()
                );
            }
        } catch (RuntimeException ex) {
            int failures = previousFailures + 1;
            retainUnscheduledLocked(event, executeAt, placeholder, failures);

            if (failures == 1) {
                log.error(
                        "Owner lookup recovery scheduling failed: ownerId={}, generation={}",
                        event.ownerId(),
                        event.generation(),
                        ex
                );
            } else if (failures % FAILURE_LOG_SUMMARY_INTERVAL == 0) {
                log.warn(
                        "Owner lookup recovery scheduling still failing (attempts={}): ownerId={}, generation={}, cause={}",
                        failures,
                        event.ownerId(),
                        event.generation(),
                        ex.getMessage()
                );
            } else {
                log.debug(
                        "Owner lookup recovery scheduling retry failed (attempts={}): ownerId={}, generation={}",
                        failures,
                        event.ownerId(),
                        event.generation()
                );
            }
        } finally {
            scheduling = previousScheduling;
        }
    }

    private void retainUnscheduledLocked(
            StudyRoomOwnerLookupFailedEvent event,
            Instant executeAt,
            Pending expectedPlaceholder,
            int failureCount
    ) {
        if (expectedPlaceholder != null && pending.get(event.ownerId()) != expectedPlaceholder) {
            return;
        }
        if (shuttingDown || !isCurrentOffline(event)) {
            pending.remove(event.ownerId());
            return;
        }
        pending.put(
                event.ownerId(),
                new Pending(
                        expectedPlaceholder != null ? expectedPlaceholder.token() : new Object(),
                        event,
                        executeAt,
                        null,
                        failureCount
                )
        );
    }

    private void execute(
            StudyRoomOwnerLookupFailedEvent event,
            Object token,
            int previousFailures
    ) {
        UUID ownerId = event.ownerId();
        long generation = event.generation();

        // 다른 세대로 교체됐거나 이미 종료된 작업은 무시
        synchronized (this) {
            Pending current = pending.get(ownerId);
            if (current == null
                    || current.token() != token
                    || current.event().generation() != generation) {
                return;
            }
            pending.remove(ownerId);
        }

        boolean retry = false;
        int nextFailures = previousFailures;

        try {
            if (!isCurrentOffline(event)) {
                return;
            }

            var roomId = roomMemberRepository
                    .findActiveOwnedRoomId(
                            ownerId,
                            StudyRoomStatus.ACTIVE
                    );

            if (roomId.isEmpty()) {
                return;
            }

            registry.runIfStillOffline(
                    ownerId,
                    generation,
                    () -> txService.pauseForOwnerOffline(
                            roomId.get(),
                            ownerId
                    )
            );

            if (previousFailures > 0) {
                log.info(
                        "Owner lookup recovery succeeded after {} failures: ownerId={}, generation={}",
                        previousFailures,
                        ownerId,
                        generation
                );
            }

        } catch (RuntimeException ex) {
            nextFailures = previousFailures + 1;
            if (nextFailures == 1) {
                log.warn(
                        "Owner lookup recovery failed: ownerId={}, generation={}",
                        ownerId,
                        generation,
                        ex
                );
            } else if (nextFailures % FAILURE_LOG_SUMMARY_INTERVAL == 0) {
                log.warn(
                        "Owner lookup recovery still failing (attempts={}): ownerId={}, generation={}, cause={}",
                        nextFailures,
                        ownerId,
                        generation,
                        ex.getMessage()
                );
            } else {
                log.debug(
                        "Owner lookup recovery retry failed (attempts={}): ownerId={}, generation={}",
                        nextFailures,
                        ownerId,
                        generation
                );
            }

            retry = isCurrentOffline(event);
        }

        if (retry) {
            synchronized (this) {
                if (!shuttingDown
                        && !pending.containsKey(ownerId)
                        && isCurrentOffline(event)) {
                    if (scheduling) {
                        retainUnscheduledLocked(
                                event,
                                clock.instant().plus(retryDelay),
                                null,
                                nextFailures
                        );
                    } else {
                        scheduleLocked(
                                event,
                                clock.instant().plus(retryDelay),
                                nextFailures
                        );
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
        for (Map.Entry<UUID, Pending> entry : List.copyOf(pending.entrySet())) {
            UUID ownerId = entry.getKey();
            Pending current = entry.getValue();

            if (!isCurrentOffline(current.event())) {
                pending.remove(ownerId);
                cancelFuture(current);
                continue;
            }

            if (current.future() != null) {
                continue;
            }

            Instant target = current.executeAt().isBefore(now)
                    ? now
                    : current.executeAt();

            scheduleLocked(current.event(), target, current.failureCount());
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

    public synchronized boolean hasPending(UUID ownerId) {
        return pending.containsKey(ownerId);
    }

    public synchronized boolean hasUnscheduledPending(UUID ownerId) {
        Pending p = pending.get(ownerId);
        return p != null && p.future() == null;
    }

    private record Pending(
            Object token,
            StudyRoomOwnerLookupFailedEvent event,
            Instant executeAt,
            ScheduledFuture<?> future,
            int failureCount
    ) {}
}
