package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;

import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaylistChangedEvent;

import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomPlaybackStatus;
import com.notgae.backend.studyroom.domain.StudyRoomPlaylistItem;
import com.notgae.backend.studyroom.domain.StudyRoomQueueStatus;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;

import com.notgae.backend.studyroom.repository.StudyRoomPlaylistItemRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class StudyRoomQueuePlaybackService {

    private final StudyRoomRepository roomRepository;
    private final StudyRoomPlaylistItemRepository playlistRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    /**
     * 방이 자동재생 가능한 상태라면
     * 가장 먼저 대기 중인 영상을 재생 대상으로 전환한다.
     *
     * 주의:
     * - 내부 서비스용 메서드
     * - 외부 사용자에게 직접 노출하지 않는다.
     * - 방장 온라인 여부는 이후 호출 계층에서 검증한다.
     *
     * @param expectedRevision 호출자가 알고 있는 재생 revision
     * @return 시작한 영상 정보, 시작하지 않았다면 Optional.empty()
     */
    @Transactional
    public Optional<QueueStartResult> startNextIfIdle(
            Long roomId,
            long expectedRevision
    ) {

        if (roomId == null || expectedRevision < 0) {
            throw new IllegalArgumentException(
                    "roomId 및 expectedRevision이 올바르지 않습니다."
            );
        }

        // =====================================
        // 1. 방 단위 비관적 락 획득
        // =====================================

        StudyRoom room = roomRepository
                .findByIdForUpdate(roomId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.ROOM_NOT_FOUND
                        )
                );

        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.ROOM_NOT_ACTIVE
            );
        }

        // =====================================
        // 2. 자동재생 가능한 상태인지 확인
        // =====================================

        if (!room.isWatchEnabled()
                || !room.isAutoPlaybackEnabled()) {
            return Optional.empty();
        }

        // 오래된 자동 진행 요청 방지
        if (room.playbackRevision() != expectedRevision) {
            return Optional.empty();
        }

        Instant now = Instant.now(clock);

        // 이미 선택된 자동재생 영상이 있으면 시작 금지
        if (room.getPlaybackItem() != null) {
            return Optional.empty();
        }

        // 기존 수동재생 또는 PAUSED 상태를 덮어쓰지 않음
        if (room.playbackSnapshot(now).status()
                != StudyRoomPlaybackStatus.STOPPED) {
            return Optional.empty();
        }

        // =====================================
        // 3. FIFO: 가장 앞의 QUEUED 영상 조회
        // =====================================

        Optional<StudyRoomPlaylistItem> candidate =
                playlistRepository
                        .findFirstByRoom_IdAndQueueStatusOrderBySortOrderAscIdAsc(
                                roomId,
                                StudyRoomQueueStatus.QUEUED
                        );

        if (candidate.isEmpty()) {
            return Optional.empty();
        }

        StudyRoomPlaylistItem item = candidate.get();

        // 이전에 등록된 미검증 영상은 아직 재생하지 않음
        if (item.getDurationMs() == null
                || item.getDurationMs() <= 0) {
            return Optional.empty();
        }

        // =====================================
        // 4. 현재 재생 대상으로 전환
        // =====================================

        item.markPlaying(now);

        room.changePlaybackItem(item);

        // 기존 StudyRoom의 재생 도메인 로직 재사용
        // 여기서 playbackRevision이 증가한다.
        room.startPlayback(
                item.getVideoId(),
                0L,
                now
        );

        // SQL 실행 및 DB 제약조건 확인
        playlistRepository.flush();

        // =====================================
        // 5. 변경 이벤트 발행
        // =====================================

        eventPublisher.publishEvent(
                new StudyRoomPlaylistChangedEvent(roomId)
        );

        eventPublisher.publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        roomId,
                        room.playbackRevision()
                )
        );

        return Optional.of(
                new QueueStartResult(
                        item.getId(),
                        item.getVideoId(),
                        room.playbackRevision()
                )
        );
    }

    public record QueueStartResult(
            Long itemId,
            String videoId,
            long revision
    ) {}
}