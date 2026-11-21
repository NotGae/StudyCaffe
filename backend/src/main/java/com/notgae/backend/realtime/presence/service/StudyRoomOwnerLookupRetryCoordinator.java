package com.notgae.backend.realtime.presence.service;

import com.notgae.backend.realtime.event.StudyRoomOwnerLookupFailedEvent;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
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
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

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

    // ownerId -> 예약된 generation
    private final ConcurrentHashMap<UUID, Long> pending =
            new ConcurrentHashMap<>();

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
    public void onLookupFailed(
            StudyRoomOwnerLookupFailedEvent event
    ) {
        if (!isCurrentOffline(event)) {
            return;
        }

        schedule(
                event,
                event.disconnectedAt().plus(gracePeriod)
        );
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

    private void schedule(
            StudyRoomOwnerLookupFailedEvent event,
            Instant executeAt
    ) {
        AtomicBoolean accepted = new AtomicBoolean(false);

        pending.compute(event.ownerId(), (id, existing) -> {
            if (existing != null
                    && existing >= event.generation()) {
                return existing;
            }

            accepted.set(true);
            return event.generation();
        });

        if (!accepted.get()) {
            return;
        }

        try {
            var future = taskScheduler.schedule(
                    () -> execute(event),
                    executeAt
            );

            if (future == null) {
                throw new IllegalStateException(
                        "방장 오프라인 복구 작업을 예약하지 못했습니다."
                );
            }
        } catch (RuntimeException ex) {
            pending.remove(
                    event.ownerId(),
                    event.generation()
            );

            log.error(
                    "Owner lookup recovery scheduling failed: ownerId={}, generation={}",
                    event.ownerId(),
                    event.generation(),
                    ex
            );
        }
    }


    private void execute(
            StudyRoomOwnerLookupFailedEvent event
    ) {
        UUID ownerId = event.ownerId();
        long generation = event.generation();

        // 다른 세대로 교체됐거나 이미 종료된 작업은 무시
        if (!java.util.Objects.equals(
                pending.get(ownerId),
                generation
        )) {
            return;
        }

        boolean retry = false;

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

        } catch (RuntimeException ex) {
            log.warn(
                    "Owner lookup recovery failed: ownerId={}, generation={}",
                    ownerId,
                    generation,
                    ex
            );

            retry = isCurrentOffline(event);

        } finally {
            // 새로운 generation의 예약은 삭제하지 않음
            pending.remove(ownerId, generation);
        }

        if (retry && isCurrentOffline(event)) {
            schedule(
                    event,
                    clock.instant().plus(retryDelay)
            );
        }
    }

    public boolean hasPending(UUID ownerId) {
        return pending.containsKey(ownerId);
    }
}
