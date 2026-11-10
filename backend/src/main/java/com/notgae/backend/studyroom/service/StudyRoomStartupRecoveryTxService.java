package com.notgae.backend.studyroom.service;

import com.notgae.backend.realtime.event.StudyRoomAutoPlaybackSettingsChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;

import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StudyRoomStartupRecoveryTxService {

    private final StudyRoomRepository roomRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    /**
     * 하나의 스터디룸을 독립적인 트랜잭션으로 복구한다.
     *
     * 중요:
     * - 방 행에 PESSIMISTIC_WRITE 락 사용
     * - 현재 영상과 대기열 삭제 금지
     * - 상태가 변경된 경우에만 이벤트 발행
     * - 오류 발생 시 전체 트랜잭션 롤백
     */
    @Transactional
    public boolean recoverOne(Long roomId) {

        Objects.requireNonNull(roomId, "roomId");

        StudyRoom room = roomRepository
                .findByIdForUpdate(roomId)
                .orElse(null);

        if (room == null
                || room.getStatus() != StudyRoomStatus.ACTIVE) {
            return false;
        }

        long previousPlaybackRevision =
                room.playbackRevision();

        long previousAutoRevision =
                room.getAutoPlaybackRevision();

        boolean changed = room.recoverAfterServerRestart(
                Instant.now(clock)
        );

        if (!changed) {
            return false;
        }

        if (room.getAutoPlaybackRevision()
                != previousAutoRevision) {

            eventPublisher.publishEvent(
                    new StudyRoomAutoPlaybackSettingsChangedEvent(
                            roomId
                    )
            );
        }

        if (room.playbackRevision()
                != previousPlaybackRevision) {

            eventPublisher.publishEvent(
                    new StudyRoomPlaybackChangedEvent(
                            roomId,
                            room.playbackRevision()
                    )
            );
        }

        // 별도 save() 불필요:
        // findByIdForUpdate()가 관리 엔티티를 반환하고
        // 트랜잭션 종료 시 JPA Dirty Checking으로 반영
        return true;
    }
}