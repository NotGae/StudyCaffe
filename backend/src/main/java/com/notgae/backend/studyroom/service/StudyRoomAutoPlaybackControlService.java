package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.studyroom.dto.StudyRoomAutoPlaybackResponse;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudyRoomAutoPlaybackControlService {

    private final StudyRoomRepository roomRepository;
    private final StudyRoomOwnerConnectionRegistry registry;
    private final StudyRoomAutoPlaybackTxService txService;
    private final StudyRoomQueuePlaybackService queuePlaybackService;

    public StudyRoomAutoPlaybackResponse start(
            Long roomId,
            UUID ownerId,
            long expectedRevision,
            long expectedAutoRevision
    ) {
        return executeWhileOwnerOnline(
                roomId,
                ownerId,
                () -> txService.start(
                        roomId,
                        ownerId,
                        expectedRevision,
                        expectedAutoRevision
                )
        );
    }

    public StudyRoomAutoPlaybackResponse stop(
            Long roomId,
            UUID ownerId,
            long expectedRevision,
            long expectedAutoRevision
    ) {
        return executeWhileOwnerOnline(
                roomId,
                ownerId,
                () -> txService.stop(
                        roomId,
                        ownerId,
                        expectedRevision,
                        expectedAutoRevision
                )
        );
    }

    public StudyRoomAutoPlaybackResponse skip(
            Long roomId,
            UUID ownerId,
            long expectedRevision,
            long expectedAutoRevision
    ) {
        return executeWhileOwnerOnline(
                roomId,
                ownerId,
                () -> {
                    // 첫 번째 트랜잭션: SKIPPED 이력 확정
                    var skipped = txService.skip(
                            roomId,
                            ownerId,
                            expectedRevision,
                            expectedAutoRevision
                    );

                    if (skipped.autoPlaybackEnabled()) {
                        try {
                            // 두 번째 트랜잭션: 다음 영상 시작
                            queuePlaybackService.startNextIfIdle(
                                    roomId,
                                    skipped.revision()
                            );
                        } catch (RuntimeException ex) {
                            // 건너뛴 이력은 이미 커밋됨.
                            // 유휴방 스케줄러에서 다음 시작 재시도 가능.
                            log.error(
                                    "Next video start failed after skip: roomId={}, itemId={}",
                                    roomId,
                                    skipped.skippedItemId(),
                                    ex
                            );
                        }
                    }

                    return txService.get(roomId, ownerId);
                }
        );
    }

    public StudyRoomAutoPlaybackResponse get(
            Long roomId,
            UUID memberId
    ) {
        return txService.get(roomId, memberId);
    }


    /**
     * 방장이 온라인인 동안에만 다음 대기열 영상을 시작한다.
     *
     * 스케줄러 내부에서 호출하며, 방장 오프라인이면
     * 예외 대신 Optional.empty()를 반환한다.
     *
     * 이 메서드에는 @Transactional을 붙이지 않는다.
     * Registry 락을 유지한 상태에서 별도 트랜잭션
     * Service가 실행 및 커밋되어야 한다.
     */
    public Optional<StudyRoomQueuePlaybackService.QueueStartResult>
    startNextIfOwnerOnline(
            Long roomId,
            long expectedRevision
    ) {
        Objects.requireNonNull(roomId, "roomId");

        if (expectedRevision < 0) {
            throw new IllegalArgumentException(
                    "expectedRevision은 0 이상이어야 합니다."
            );
        }

        UUID ownerId = roomRepository
                .findOwnerIdForQueueStart(roomId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.ROOM_NOT_FOUND)
                );

        AtomicReference<
                Optional<StudyRoomQueuePlaybackService.QueueStartResult>
                > result = new AtomicReference<>(Optional.empty());

        registry.runIfOnline(
                ownerId,
                () -> result.set(
                        queuePlaybackService.startNextIfIdle(
                                roomId,
                                expectedRevision
                        )
                )
        );

        return result.get();
    }


    private <T> T executeWhileOwnerOnline(
            Long roomId,
            UUID ownerId,
            Supplier<T> operation
    ) {
        Objects.requireNonNull(roomId, "roomId");
        Objects.requireNonNull(ownerId, "ownerId");

        UUID actualOwnerId = roomRepository
                .findOwnerIdForQueueStart(roomId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.ROOM_NOT_FOUND)
                );

        if (!actualOwnerId.equals(ownerId)) {
            throw new BusinessException(ErrorCode.ROOM_OWNER_ONLY);
        }

        AtomicReference<T> result = new AtomicReference<>();

        boolean executed = registry.runIfOnline(
                actualOwnerId,
                () -> result.set(operation.get())
        );

        if (!executed) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "방장이 스터디룸에 온라인으로 연결되어 있지 않습니다."
            );
        }

        return result.get();
    }
}