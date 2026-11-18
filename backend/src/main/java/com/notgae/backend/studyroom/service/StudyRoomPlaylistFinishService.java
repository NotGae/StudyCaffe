package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;

import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaylistChangedEvent;

import com.notgae.backend.studyroom.domain.*;

import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistHistoryRepository;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistItemRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StudyRoomPlaylistFinishService {

    private final StudyRoomRepository roomRepository;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final StudyRoomPlaylistItemRepository playlistRepository;
    private final StudyRoomPlaylistHistoryRepository historyRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    // =========================================
    // 1. 서버 기준 영상 완료
    // =========================================

    @Transactional
    public Optional<FinishResult> completeIfElapsed(
            Long roomId,
            long expectedRevision
    ) {
        validateInput(roomId, expectedRevision);

        StudyRoom room = getLockedRoom(roomId);

        // 오래된 스케줄러 요청은 무시
        if (room.playbackRevision() != expectedRevision) {
            return Optional.empty();
        }

        StudyRoomPlaylistItem item = room.getPlaybackItem();

        if (item == null) {
            return Optional.empty();
        }

        if (item.getQueueStatus() != StudyRoomQueueStatus.PLAYING) {
            return Optional.empty();
        }

        Instant now = Instant.now(clock);

        StudyRoomPlaybackSnapshot snapshot =
                room.playbackSnapshot(now);

        // 일시정지 상태에서는 자동 완료하지 않음
        if (snapshot.status() != StudyRoomPlaybackStatus.PLAYING) {
            return Optional.empty();
        }

        if (!Objects.equals(
                snapshot.videoId(),
                item.getVideoId()
        )) {
            return Optional.empty();
        }

        Long durationMs = item.getDurationMs();

        // 길이가 확인되지 않은 영상은 완료 판정 불가
        if (durationMs == null || durationMs <= 0) {
            return Optional.empty();
        }

        // 서버 기준 현재 위치가 영상 끝에 도달했는지 확인
        if (snapshot.currentPositionMs() < durationMs) {
            return Optional.empty();
        }

        return Optional.of(
                finishCurrent(
                        room,
                        item,
                        StudyRoomQueueFinalStatus.COMPLETED,
                        now,
                        null
                )
        );
    }

    // =========================================
    // 2. 방장의 현재 영상 건너뛰기
    // =========================================

    @Transactional
    public FinishResult skipCurrent(
            Long roomId,
            UUID memberId,
            long expectedRevision
    ) {
        validateInput(roomId, expectedRevision);
        Objects.requireNonNull(memberId);

        StudyRoom room = getLockedRoom(roomId);

        if (!roomMemberRepository.existsByRoomIdAndMemberId(
                roomId,
                memberId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "스터디룸 가입 회원만 이용할 수 있습니다."
            );
        }

        if (!room.isOwner(memberId)) {
            throw new BusinessException(
                    ErrorCode.ROOM_OWNER_ONLY
            );
        }

        // 방장의 명령은 stale revision을 409로 반환
        requireRevision(room, expectedRevision);

        StudyRoomPlaylistItem item = requireCurrentPlayingItem(
                room,
                Instant.now(clock)
        );

        return finishCurrent(
                room,
                item,
                StudyRoomQueueFinalStatus.SKIPPED,
                Instant.now(clock),
                null
        );
    }

    // =========================================
    // 3. 현재 재생 영상의 서버 검증 실패
    //
    // 내부 서비스 전용
    // 브라우저 onError 만으로 호출하면 안 됨
    // =========================================

    @Transactional
    public Optional<FinishResult> failCurrent(
            Long roomId,
            long expectedRevision,
            String failureReason
    ) {
        validateInput(roomId, expectedRevision);
        validateFailureReason(failureReason);

        StudyRoom room = getLockedRoom(roomId);

        if (room.playbackRevision() != expectedRevision) {
            return Optional.empty();
        }

        StudyRoomPlaylistItem item = room.getPlaybackItem();

        if (item == null
                || item.getQueueStatus() != StudyRoomQueueStatus.PLAYING) {
            return Optional.empty();
        }

        Instant now = Instant.now(clock);

        if (!isCurrentPlayback(room, item, now)) {
            return Optional.empty();
        }

        return Optional.of(
                finishCurrent(
                        room,
                        item,
                        StudyRoomQueueFinalStatus.FAILED,
                        now,
                        failureReason
                )
        );
    }

    // =========================================
    // 4. 아직 재생 전인 QUEUED 영상 실패
    // =========================================

    @Transactional
    public FinishResult failQueued(
            Long roomId,
            Long itemId,
            String failureReason
    ) {
        Objects.requireNonNull(roomId);
        Objects.requireNonNull(itemId);
        validateFailureReason(failureReason);

        StudyRoom room = getLockedRoom(roomId);

        StudyRoomPlaylistItem item =
                playlistRepository.findByIdAndRoom_Id(
                        itemId,
                        roomId
                ).orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "대기열 영상을 찾을 수 없습니다."
                        )
                );

        if (item.getQueueStatus() != StudyRoomQueueStatus.QUEUED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "대기 중인 영상만 처리할 수 있습니다."
            );
        }

        if (room.getPlaybackItem() != null
                && Objects.equals(
                room.getPlaybackItem().getId(),
                itemId
        )) {
            throw new IllegalStateException(
                    "현재 재생 대상으로 선택된 영상을 QUEUED 실패 처리할 수 없습니다."
            );
        }

        Instant now = Instant.now(clock);

        StudyRoomPlaylistHistory history =
                StudyRoomPlaylistHistory.failed(
                        item,
                        now,
                        failureReason
                );

        historyRepository.saveAndFlush(history);

        // 현재 재생 상태는 변경되지 않으므로
        // PLAYBACK_CHANGED는 발행하지 않는다.
        deleteArchivedItemAndNotify(roomId, item);

        return new FinishResult(
                itemId,
                StudyRoomQueueFinalStatus.FAILED,
                room.playbackRevision()
        );
    }

    // =========================================
    // 5. 실제 현재 영상 종료 처리
    // =========================================

    private FinishResult finishCurrent(
            StudyRoom room,
            StudyRoomPlaylistItem item,
            StudyRoomQueueFinalStatus finalStatus,
            Instant finishedAt,
            String failureReason
    ) {
        Long roomId = room.getId();
        Long itemId = item.getId();

        // 먼저 원본 영상 데이터를 이력에 보존
        StudyRoomPlaylistHistory history = switch (finalStatus) {

            case COMPLETED ->
                    StudyRoomPlaylistHistory.completed(
                            item,
                            finishedAt
                    );

            case SKIPPED ->
                    StudyRoomPlaylistHistory.skipped(
                            item,
                            finishedAt
                    );

            case CANCELLED -> throw new IllegalArgumentException("Cancellation requires room closure");

            case FAILED ->
                    StudyRoomPlaylistHistory.failed(
                            item,
                            finishedAt,
                            failureReason
                    );
        };

        historyRepository.saveAndFlush(history);

        // 기존 재생 도메인 로직을 통해
        // STOPPED 처리 및 revision 증가
        boolean playbackStopped =
                room.stopPlaybackIfVideo(item.getVideoId());

        if (!playbackStopped) {
            throw new IllegalStateException(
                    "현재 영상의 재생 상태를 종료하지 못했습니다."
            );
        }

        // 삭제할 원본 항목의 FK 참조 먼저 해제
        room.changePlaybackItem(null);

        // study_rooms.playback_item_id = NULL
        // 실제 SQL을 먼저 실행하여 FK 위반 방지
        roomRepository.flush();

        deleteArchivedItemAndNotify(roomId, item);

        eventPublisher.publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        roomId,
                        room.playbackRevision()
                )
        );

        return new FinishResult(
                itemId,
                finalStatus,
                room.playbackRevision()
        );
    }

    // =========================================
    // 내부 검증
    // =========================================

    private StudyRoom getLockedRoom(Long roomId) {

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

        return room;
    }

    private void validateInput(
            Long roomId,
            long expectedRevision
    ) {
        if (roomId == null || expectedRevision < 0) {
            throw new IllegalArgumentException(
                    "roomId 또는 expectedRevision이 올바르지 않습니다."
            );
        }
    }

    private void requireRevision(
            StudyRoom room,
            long expectedRevision
    ) {
        if (room.playbackRevision() != expectedRevision) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "재생 상태가 다른 요청에 의해 변경되었습니다."
            );
        }
    }

    private StudyRoomPlaylistItem requireCurrentPlayingItem(
            StudyRoom room,
            Instant now
    ) {
        StudyRoomPlaylistItem item = room.getPlaybackItem();

        if (item == null
                || item.getQueueStatus() != StudyRoomQueueStatus.PLAYING
                || !isCurrentPlayback(room, item, now)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "현재 종료할 수 있는 재생 영상이 없습니다."
            );
        }

        return item;
    }

    private boolean isCurrentPlayback(
            StudyRoom room,
            StudyRoomPlaylistItem item,
            Instant now
    ) {
        StudyRoomPlaybackSnapshot snapshot =
                room.playbackSnapshot(now);

        boolean active =
                snapshot.status() == StudyRoomPlaybackStatus.PLAYING
                        || snapshot.status() == StudyRoomPlaybackStatus.PAUSED;

        return active
                && Objects.equals(
                snapshot.videoId(),
                item.getVideoId()
        );
    }

    private void validateFailureReason(String failureReason) {

        if (failureReason == null
                || failureReason.isBlank()
                || failureReason.length() > 500) {
            throw new IllegalArgumentException(
                    "실패 사유는 1~500자여야 합니다."
            );
        }
    }

    /**
     * 이력 저장이 완료된 영상을 활성 대기열에서 제거한다.
     *
     * 호출 전:
     * - 이력은 saveAndFlush 되어 있어야 한다.
     * - 현재 재생 영상이라면 playback_item_id FK 참조가
     *   해제되고 roomRepository.flush()가 완료되어야 한다.
     *
     * 호출 순서: 삭제 -> Flush -> 재생목록 변경 이벤트
     */
    private void deleteArchivedItemAndNotify(
            Long roomId,
            StudyRoomPlaylistItem item
    ) {
        playlistRepository.delete(item);
        playlistRepository.flush();

        publishPlaylistChanged(roomId);
    }

    private void publishPlaylistChanged(Long roomId) {
        eventPublisher.publishEvent(
                new StudyRoomPlaylistChangedEvent(roomId)
        );
    }

    public record FinishResult(
            Long itemId,
            StudyRoomQueueFinalStatus finalStatus,
            long revision
    ) {}
}