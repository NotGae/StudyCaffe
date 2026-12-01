
package com.notgae.backend.studyroom.scheduler;

import com.notgae.backend.studyroom.watch.scheduler.StudyRoomPlaybackCompletionScheduler;
import com.notgae.backend.studyroom.watch.service.StudyRoomAutoPlaybackControlService;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaybackScanService;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaylistFinishService;
import com.notgae.backend.studyroom.watch.service.StudyRoomQueuePlaybackService;
import com.notgae.backend.studyroom.watch.service.StudyRoomRecoveryGate;

import com.notgae.backend.studyroom.watch.domain.StudyRoomQueueFinalStatus;
import com.notgae.backend.studyroom.service.*;

import com.notgae.backend.studyroom.watch.service.StudyRoomPlaybackScanService.DuePlayback;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaybackScanService.ScanBatch;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaybackScanService.IdleCandidate;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaybackScanService.IdleScanBatch;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaylistFinishService.FinishResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomPlaybackCompletionSchedulerTest {

    @Mock
    StudyRoomPlaybackScanService scanService;

    @Mock
    StudyRoomPlaylistFinishService finishService;

    @Mock
    StudyRoomAutoPlaybackControlService autoPlaybackControlService;

    private StudyRoomPlaybackCompletionScheduler scheduler;

    @BeforeEach
    void setUp() {

        scheduler = new StudyRoomPlaybackCompletionScheduler(
                scanService,
                finishService,
                autoPlaybackControlService,
                2,
                new StudyRoomRecoveryGate(false)
        );

        // 기본적으로 자동 시작 가능한 유휴 방이 없다고 가정
        lenient().when(scanService.scanIdleAfter(
                anyLong(),
                eq(2)
        )).thenAnswer(invocation -> {

            long afterId = invocation.getArgument(0);

            return new IdleScanBatch(
                    0,
                    afterId,
                    List.of()
            );
        });
    }

    @Test
    void completedVideo_callsFinishService() {

        when(scanService.scanAfter(0L, 2))
                .thenReturn(
                        new ScanBatch(
                                1,
                                3L,
                                List.of(
                                        new DuePlayback(3L, 10L, 1L)
                                )
                        )
                );

        when(finishService.completeIfElapsed(3L, 1L))
                .thenReturn(
                        Optional.of(
                                new FinishResult(
                                        10L,
                                        StudyRoomQueueFinalStatus.COMPLETED,
                                        2L
                                )
                        )
                );

        var result = scheduler.runOnce();

        assertThat(result.scannedCount()).isEqualTo(1);
        assertThat(result.dueCount()).isEqualTo(1);
        assertThat(result.completedCount()).isEqualTo(1);
        assertThat(result.failedCount()).isZero();

        verify(finishService).completeIfElapsed(3L, 1L);
    }

    @Test
    void staleRevision_doesNotCountAsCompletion() {

        when(scanService.scanAfter(0L, 2))
                .thenReturn(
                        new ScanBatch(
                                1,
                                3L,
                                List.of(
                                        new DuePlayback(3L, 10L, 1L)
                                )
                        )
                );

        when(finishService.completeIfElapsed(3L, 1L))
                .thenReturn(Optional.empty());

        var result = scheduler.runOnce();

        assertThat(result.dueCount()).isEqualTo(1);
        assertThat(result.completedCount()).isZero();
        assertThat(result.failedCount()).isZero();
    }

    @Test
    void oneRoomFailure_doesNotBlockOtherRoom() {

        when(scanService.scanAfter(0L, 2))
                .thenReturn(
                        new ScanBatch(
                                2,
                                4L,
                                List.of(
                                        new DuePlayback(3L, 10L, 1L),
                                        new DuePlayback(4L, 20L, 5L)
                                )
                        )
                );

        when(finishService.completeIfElapsed(3L, 1L))
                .thenThrow(
                        new IllegalStateException("DB 오류")
                );

        when(finishService.completeIfElapsed(4L, 5L))
                .thenReturn(
                        Optional.of(
                                new FinishResult(
                                        20L,
                                        StudyRoomQueueFinalStatus.COMPLETED,
                                        6L
                                )
                        )
                );

        var result = scheduler.runOnce();

        assertThat(result.completedCount()).isEqualTo(1);
        assertThat(result.failedCount()).isEqualTo(1);

        verify(finishService).completeIfElapsed(3L, 1L);
        verify(finishService).completeIfElapsed(4L, 5L);
    }

    @Test
    void keysetCursor_advancesAndResets() {

        when(scanService.scanAfter(0L, 2))
                .thenReturn(
                        new ScanBatch(
                                2,
                                20L,
                                List.of()
                        )
                );

        when(scanService.scanAfter(20L, 2))
                .thenReturn(
                        new ScanBatch(
                                1,
                                30L,
                                List.of()
                        )
                );

        // 1차: ID 20까지 확인
        scheduler.runOnce();

        // 2차: ID 20 이후 확인
        scheduler.runOnce();

        // 3차: 처음부터 다시 확인
        scheduler.runOnce();

        var ordered = inOrder(scanService);

        ordered.verify(scanService).scanAfter(0L, 2);
        ordered.verify(scanService).scanAfter(20L, 2);
        ordered.verify(scanService).scanAfter(0L, 2);

        verifyNoInteractions(finishService);
    }

    @Test
    void emptyBatch_resetsCursor() {

        when(scanService.scanAfter(0L, 2))
                .thenReturn(
                        new ScanBatch(
                                2,
                                20L,
                                List.of()
                        )
                );

        when(scanService.scanAfter(20L, 2))
                .thenReturn(
                        new ScanBatch(
                                0,
                                20L,
                                List.of()
                        )
                );

        scheduler.runOnce();
        scheduler.runOnce();
        scheduler.runOnce();

        verify(scanService, times(2)).scanAfter(0L, 2);
        verify(scanService).scanAfter(20L, 2);
    }

    @Test
    void completedVideo_thenStartsNextQueuedVideo() {

        when(scanService.scanAfter(0L, 2))
                .thenReturn(
                        new ScanBatch(
                                1,
                                3L,
                                List.of(
                                        new DuePlayback(3L, 10L, 1L)
                                )
                        )
                );

        when(finishService.completeIfElapsed(3L, 1L))
                .thenReturn(
                        Optional.of(
                                new FinishResult(
                                        10L,
                                        StudyRoomQueueFinalStatus.COMPLETED,
                                        2L
                                )
                        )
                );

        // A 영상 완료 후 유휴 방으로 조회
        when(scanService.scanIdleAfter(0L, 2))
                .thenReturn(
                        new IdleScanBatch(
                                1,
                                3L,
                                List.of(
                                        new IdleCandidate(3L, 2L)
                                )
                        )
                );

        when(autoPlaybackControlService.startNextIfOwnerOnline(3L, 2L))
                .thenReturn(
                        Optional.of(
                                new StudyRoomQueuePlaybackService.QueueStartResult(
                                        20L,
                                        "bbbbbbbbbbb",
                                        3L
                                )
                        )
                );

        var result = scheduler.runOnce();

        assertThat(result.completedCount()).isEqualTo(1);
        assertThat(result.startedCount()).isEqualTo(1);
        assertThat(result.failedCount()).isZero();

        var ordered = inOrder(
                finishService,
                autoPlaybackControlService
        );

        ordered.verify(finishService)
                .completeIfElapsed(3L, 1L);

        ordered.verify(autoPlaybackControlService)
                .startNextIfOwnerOnline(3L, 2L);
    }

    @Test
    void offlineOwner_doesNotStartNextVideo() {

        when(scanService.scanAfter(0L, 2))
                .thenReturn(
                        new ScanBatch(
                                1,
                                3L,
                                List.of(
                                        new DuePlayback(3L, 10L, 1L)
                                )
                        )
                );

        when(finishService.completeIfElapsed(3L, 1L))
                .thenReturn(
                        Optional.of(
                                new FinishResult(
                                        10L,
                                        StudyRoomQueueFinalStatus.COMPLETED,
                                        2L
                                )
                        )
                );

        when(scanService.scanIdleAfter(0L, 2))
                .thenReturn(
                        new IdleScanBatch(
                                1,
                                3L,
                                List.of(
                                        new IdleCandidate(3L, 2L)
                                )
                        )
                );

        // 방장 온라인 확인 단계에서 시작 거부
        when(autoPlaybackControlService.startNextIfOwnerOnline(3L, 2L))
                .thenReturn(Optional.empty());

        var result = scheduler.runOnce();

        assertThat(result.completedCount()).isEqualTo(1);
        assertThat(result.startedCount()).isZero();
        assertThat(result.failedCount()).isZero();
    }

    @Test
    void transientStartFailure_retriesOnNextIdleScan() {

        when(scanService.scanAfter(0L, 2))
                .thenReturn(
                        new ScanBatch(0, 0L, List.of())
                );

        var idleBatch = new IdleScanBatch(
                1,
                3L,
                List.of(
                        new IdleCandidate(3L, 2L)
                )
        );

        when(scanService.scanIdleAfter(0L, 2))
                .thenReturn(idleBatch);

        when(autoPlaybackControlService.startNextIfOwnerOnline(3L, 2L))
                .thenThrow(
                        new IllegalStateException("임시 DB 장애")
                )
                .thenReturn(
                        Optional.of(
                                new StudyRoomQueuePlaybackService.QueueStartResult(
                                        20L,
                                        "bbbbbbbbbbb",
                                        3L
                                )
                        )
                );

        var first = scheduler.runOnce();

        assertThat(first.startedCount()).isZero();
        assertThat(first.failedCount()).isEqualTo(1);

        // 다음 tick에서 유휴 방 재발견
        var second = scheduler.runOnce();

        assertThat(second.startedCount()).isEqualTo(1);
        assertThat(second.failedCount()).isZero();

        verify(autoPlaybackControlService, times(2))
                .startNextIfOwnerOnline(3L, 2L);
    }

    @Test
    void startupRecoveryInProgress_skipsCompletionAndAutoStart() {

        var gate = new StudyRoomRecoveryGate(true);

        var schedulerDuringRecovery =
                new StudyRoomPlaybackCompletionScheduler(
                        scanService,
                        finishService,
                        autoPlaybackControlService,
                        2,
                        gate
                );

        var result = schedulerDuringRecovery.runOnce();

        assertThat(result.completedCount()).isZero();
        assertThat(result.startedCount()).isZero();

        verifyNoInteractions(
                scanService,
                finishService,
                autoPlaybackControlService
        );
    }
}
