package com.notgae.backend.realtime.presence.service;

import com.notgae.backend.realtime.event.StudyRoomOwnerConnectionChangedEvent;
import com.notgae.backend.studyroom.service.StudyRoomOwnerOfflineTxService;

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
public class StudyRoomOwnerOfflineGraceCoordinator {

    private final StudyRoomOwnerConnectionRegistry registry;
    private final StudyRoomOwnerOfflineTxService txService;
    private final TaskScheduler taskScheduler;
    private final Clock clock;

    private final Duration gracePeriod;
    private final Duration retryDelay;

    // roomId -> 예약된 유예 작업
    // 접근은 Coordinator의 synchronized 블록 안에서만 수행
    private final Map<Long, Pending> pending = new HashMap<>();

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
                && existing.generation() >= event.generation()) {
            return;
        }

        if (existing != null) {
            existing.future().cancel(false);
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
        if (event.generation() < existing.generation()) {
            return;
        }

        pending.remove(event.roomId());

        existing.future().cancel(false);

        log.debug(
                "Owner offline grace cancelled: roomId={}, generation={}",
                event.roomId(),
                existing.generation()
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

        Instant executeAt = clock.instant().plus(delay);

        try {

            ScheduledFuture<?> future =
                    taskScheduler.schedule(
                            () -> onGraceExpired(event),
                            executeAt
                    );

            if (future == null) {
                log.error(
                        "Owner offline task was not scheduled: roomId={}",
                        event.roomId()
                );
                return;
            }

            pending.put(
                    event.roomId(),
                    new Pending(
                            event.ownerId(),
                            event.generation(),
                            future
                    )
            );

            log.debug(
                    "Owner offline grace scheduled: roomId={}, generation={}, delaySeconds={}",
                    event.roomId(),
                    event.generation(),
                    delay.toSeconds()
            );

        } catch (RuntimeException ex) {

            log.error(
                    "Owner offline scheduling failed: roomId={}, generation={}",
                    event.roomId(),
                    event.generation(),
                    ex
            );
        }
    }

    // =========================================
    // 4. 유예 만료 실행
    // =========================================

    private void onGraceExpired(
            StudyRoomOwnerConnectionChangedEvent event
    ) {

        // 실행 예정 작업이 여전히 유효한지 확인
        synchronized (this) {

            Pending current = pending.get(event.roomId());

            if (current == null
                    || current.generation() != event.generation()
                    || !current.ownerId().equals(event.ownerId())) {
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

            if (!executed) {
                log.debug(
                        "Owner returned before offline pause: roomId={}, generation={}",
                        event.roomId(),
                        event.generation()
                );
            }

        } catch (RuntimeException ex) {

            log.error(
                    "Owner offline pause failed: roomId={}, generation={}",
                    event.roomId(),
                    event.generation(),
                    ex
            );

            // DB 장애 시 방장이 여전히 오프라인이라면 재시도
            synchronized (this) {

                if (!pending.containsKey(event.roomId())
                        && isCurrentOffline(event)) {

                    schedule(event, retryDelay);
                }
            }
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

    private record Pending(
            UUID ownerId,
            long generation,
            ScheduledFuture<?> future
    ) {}
}