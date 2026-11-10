package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;

import com.notgae.backend.realtime.presence.service
        .StudyRoomOwnerConnectionRegistry;

import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
public class StudyRoomOnlineQueuePlaybackService {

    private final StudyRoomRepository roomRepository;
    private final StudyRoomOwnerConnectionRegistry connectionRegistry;
    private final StudyRoomQueuePlaybackService queuePlaybackService;

    /**
     * 방장 온라인 상태를 확인한 뒤 다음 영상을 시작한다.
     *
     * 트랜잭션은 기존 queuePlaybackService에서 시작하고
     * 이 메서드에는 @Transactional을 붙이지 않는다.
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

        // 여기에서는 DB Lock을 걸지 않는다.
        UUID ownerId = roomRepository
                .findOwnerIdForQueueStart(roomId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.ROOM_NOT_FOUND
                        )
                );

        AtomicReference<
                Optional<StudyRoomQueuePlaybackService.QueueStartResult>
                > result = new AtomicReference<>(Optional.empty());

        /*
         * Registry 온라인 확인
         *   -> 기존 FIFO @Transactional 서비스 호출
         *   -> PostgreSQL Lock 및 COMMIT
         *   -> Registry 락 해제
         *
         * 같은 Registry 락을 사용하는 방장 이탈 처리가
         * 중간에 끼어들지 못한다.
         */
        connectionRegistry.runIfOnline(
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
}