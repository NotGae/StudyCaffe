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