package com.notgae.backend.studyroom.scheduler;

import com.notgae.backend.studyroom.service.*;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(
        prefix = "notgae.playlist.completion",
        name = "enabled",
        havingValue = "true"
)
public class StudyRoomPlaybackCompletionScheduler {

    private final StudyRoomPlaybackCompletionScanService completionScanService;
    private final StudyRoomPlaylistFinishService finishService;
    private final StudyRoomIdleAutoPlaybackScanService idleScanService;
    private final StudyRoomOnlineQueuePlaybackService onlineQueueService;
    private final StudyRoomRecoveryGate recoveryGate;

    private final int batchSize;

    private long lastCompletionRoomId = 0L;
    private long lastIdleRoomId = 0L;

    public StudyRoomPlaybackCompletionScheduler(
            StudyRoomPlaybackCompletionScanService completionScanService,
            StudyRoomPlaylistFinishService finishService,
            StudyRoomIdleAutoPlaybackScanService idleScanService,
            StudyRoomOnlineQueuePlaybackService onlineQueueService,

            @Value("${notgae.playlist.completion.batch-size:100}")
            int batchSize,

            StudyRoomRecoveryGate recoveryGate
    ) {
        if (batchSize < 1 || batchSize > 1000) {
            throw new IllegalArgumentException(
                    "batch-size는 1~1000이어야 합니다."
            );
        }

        this.completionScanService = completionScanService;
        this.finishService = finishService;
        this.idleScanService = idleScanService;
        this.onlineQueueService = onlineQueueService;
        this.batchSize = batchSize;
        this.recoveryGate = recoveryGate;
    }

    @Scheduled(
            fixedDelayString =
                    "${notgae.playlist.completion.fixed-delay-ms:1000}",
            initialDelayString =
                    "${notgae.playlist.completion.initial-delay-ms:10000}"
    )
    public void scheduledTick() {

        TickResult result = runOnce();

        if (result.completedCount() > 0
                || result.startedCount() > 0
                || result.failedCount() > 0) {

            log.info(
                    "Playlist tick: due={}, completed={}, started={}, failed={}",
                    result.dueCount(),
                    result.completedCount(),
                    result.startedCount(),
                    result.failedCount()
            );
        }
    }

    public synchronized TickResult runOnce() {

        if (!recoveryGate.isReady()) {

            log.debug(
                    "Completion scheduler skipped: startup recovery in progress"
            );

            return new TickResult(
                    0,
                    0,
                    0,
                    0,
                    0
            );
        }

        int completed = 0;
        int started = 0;
        int failed = 0;

        // ====================================
        // 1. 서버 기준 영상 완료 처리
        // ====================================

        var completionBatch = completionScanService.scanAfter(
                lastCompletionRoomId,
                batchSize
        );

        lastCompletionRoomId =
                completionBatch.scannedCount() < batchSize
                        ? 0L
                        : completionBatch.lastScannedId();

        for (var due : completionBatch.duePlaybacks()) {

            try {

                var result = finishService.completeIfElapsed(
                        due.roomId(),
                        due.expectedRevision()
                );

                if (result.isPresent()) {
                    completed++;

                    log.debug(
                            "Video completed: roomId={}, itemId={}, revision={}",
                            due.roomId(),
                            due.itemId(),
                            result.get().revision()
                    );
                }

            } catch (RuntimeException ex) {

                failed++;

                log.error(
                        "Video completion failed: roomId={}, itemId={}",
                        due.roomId(),
                        due.itemId(),
                        ex
                );
            }
        }

        // ====================================
        // 2. 자동 시작 가능한 유휴 방 조회
        // ====================================

        var idleBatch = idleScanService.scanAfter(
                lastIdleRoomId,
                batchSize
        );

        lastIdleRoomId =
                idleBatch.scannedCount() < batchSize
                        ? 0L
                        : idleBatch.lastScannedId();

        // ====================================
        // 3. 방장 온라인 + 자동재생 조건 재검증
        // ====================================

        for (var candidate : idleBatch.candidates()) {

            try {

                var result =
                        onlineQueueService.startNextIfOwnerOnline(
                                candidate.roomId(),
                                candidate.expectedRevision()
                        );

                if (result.isPresent()) {

                    started++;

                    log.debug(
                            "Next video started: roomId={}, itemId={}, revision={}",
                            candidate.roomId(),
                            result.get().itemId(),
                            result.get().revision()
                    );
                }

            } catch (RuntimeException ex) {

                failed++;

                // 실패한 방의 시작은 다음 유휴방
                // 스캔 순회에서 재시도할 수 있다.
                log.error(
                        "Auto queue start failed: roomId={}",
                        candidate.roomId(),
                        ex
                );
            }
        }

        return new TickResult(
                completionBatch.scannedCount(),
                completionBatch.duePlaybacks().size(),
                completed,
                started,
                failed
        );
    }

    public record TickResult(
            int scannedCount,
            int dueCount,
            int completedCount,
            int startedCount,
            int failedCount
    ) {}
}