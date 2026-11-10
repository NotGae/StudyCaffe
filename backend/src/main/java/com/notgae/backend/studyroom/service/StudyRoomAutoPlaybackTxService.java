package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.realtime.event.*;
import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.dto.StudyRoomAutoPlaybackResponse;
import com.notgae.backend.studyroom.repository.*;

import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StudyRoomAutoPlaybackTxService {

    private final StudyRoomRepository roomRepository;
    private final StudyRoomQueuePlaybackService queuePlaybackService;
    private final StudyRoomPlaylistFinishService finishService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;
    private final StudyRoomMemberRepository roomMemberRepository;

    @Transactional
    public StudyRoomAutoPlaybackResponse start(
            Long roomId,
            UUID ownerId,
            long expectedRevision,
            long expectedAutoRevision
    ) {
        StudyRoom room = lockedAndValidated(
                roomId,
                ownerId,
                expectedRevision,
                expectedAutoRevision
        );

        if (!room.isWatchEnabled()) {
            throw conflict("같이보기가 비활성화되어 있습니다.");
        }

        Instant now = Instant.now(clock);
        var snapshot = room.playbackSnapshot(now);

        if (snapshot.status() == StudyRoomPlaybackStatus.PLAYING) {

            if (!room.isAutoPlaybackEnabled()
                    || !hasMatchingCurrentItem(room, now)) {
                throw conflict("다른 영상이 이미 재생 중입니다.");
            }

            return StudyRoomAutoPlaybackResponse.from(room, now);
        }

        if (snapshot.status() == StudyRoomPlaybackStatus.PAUSED) {

            if (!hasMatchingCurrentItem(room, now)) {
                throw conflict("재개 가능한 대기열 영상이 없습니다.");
            }

            long oldAutoRevision = room.getAutoPlaybackRevision();

            room.enableAutoPlayback();
            room.resumePlayback(now);

            if (room.getAutoPlaybackRevision() != oldAutoRevision) {
                publishSettingsChanged(roomId);
            }

            publishPlaybackChanged(room);

            return StudyRoomAutoPlaybackResponse.from(room, now);
        }

        // STOPPED: 다른 항목이 연결되어 있으면 시작하지 않음
        if (room.getPlaybackItem() != null) {
            throw conflict("현재 재생 항목이 정리되지 않았습니다.");
        }

        long oldAutoRevision = room.getAutoPlaybackRevision();

        room.enableAutoPlayback();

        if (room.getAutoPlaybackRevision() != oldAutoRevision) {
            publishSettingsChanged(roomId);
        }

        // 기존 FIFO 트랜잭션 서비스 사용.
        // 자동재생 설정 revision과 playback revision은 별개이므로
        // 기존 expectedRevision을 그대로 전달한다.
        queuePlaybackService.startNextIfIdle(
                roomId,
                expectedRevision
        );

        return StudyRoomAutoPlaybackResponse.from(
                room,
                Instant.now(clock)
        );
    }

    @Transactional
    public StudyRoomAutoPlaybackResponse stop(
            Long roomId,
            UUID ownerId,
            long expectedRevision,
            long expectedAutoRevision
    ) {
        StudyRoom room = lockedAndValidated(
                roomId,
                ownerId,
                expectedRevision,
                expectedAutoRevision
        );

        Instant now = Instant.now(clock);
        var snapshot = room.playbackSnapshot(now);

        if (!room.isAutoPlaybackEnabled()) {

            if (snapshot.status() == StudyRoomPlaybackStatus.PLAYING) {
                throw conflict("수동 재생 중인 영상입니다.");
            }

            return StudyRoomAutoPlaybackResponse.from(room, now);
        }

        boolean wasPlaying =
                snapshot.status() == StudyRoomPlaybackStatus.PLAYING;

        long oldAutoRevision = room.getAutoPlaybackRevision();

        if (wasPlaying) {
            room.pausePlayback(now);
        }

        room.disableAutoPlayback(
                StudyRoomPlaybackStopReason.MANUAL
        );

        if (room.getAutoPlaybackRevision() != oldAutoRevision) {
            publishSettingsChanged(roomId);
        }

        if (wasPlaying) {
            publishPlaybackChanged(room);
        }

        return StudyRoomAutoPlaybackResponse.from(room, now);
    }

    @Transactional
    public FinishCommandResult skip(
            Long roomId,
            UUID ownerId,
            long expectedRevision,
            long expectedAutoRevision
    ) {
        StudyRoom room = lockedAndValidated(
                roomId,
                ownerId,
                expectedRevision,
                expectedAutoRevision
        );

        if (!hasMatchingCurrentItem(room, Instant.now(clock))) {
            throw conflict("건너뛸 대기열 영상이 없습니다.");
        }

        boolean autoEnabled = room.isAutoPlaybackEnabled();

        var finished = finishService.skipCurrent(
                roomId,
                ownerId,
                expectedRevision
        );

        return new FinishCommandResult(
                finished.itemId(),
                finished.revision(),
                autoEnabled
        );
    }

    @Transactional(readOnly = true)
    public StudyRoomAutoPlaybackResponse get(
            Long roomId,
            UUID memberId
    ) {
        Objects.requireNonNull(roomId, "roomId");
        Objects.requireNonNull(memberId, "memberId");

        StudyRoom room = roomRepository.findById(roomId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.ROOM_NOT_FOUND)
                );

        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ROOM_NOT_ACTIVE);
        }

        if (!roomMemberRepository.existsByRoomIdAndMemberId(
                roomId,
                memberId
        )) {
            throw new BusinessException(ErrorCode.ROOM_NOT_JOINED);
        }

        return StudyRoomAutoPlaybackResponse.from(
                room,
                Instant.now(clock)
        );
    }

    private StudyRoom lockedAndValidated(
            Long roomId,
            UUID ownerId,
            long expectedRevision,
            long expectedAutoRevision
    ) {
        Objects.requireNonNull(roomId, "roomId");
        Objects.requireNonNull(ownerId, "ownerId");

        if (expectedRevision < 0 || expectedAutoRevision < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "revision은 0 이상이어야 합니다."
            );
        }

        StudyRoom room = roomRepository
                .findByIdForUpdate(roomId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.ROOM_NOT_FOUND)
                );

        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.ROOM_NOT_ACTIVE);
        }

        if (!room.isOwner(ownerId)) {
            throw new BusinessException(ErrorCode.ROOM_OWNER_ONLY);
        }

        if (room.playbackRevision() != expectedRevision) {
            throw conflict("재생 상태 revision이 변경되었습니다.");
        }

        if (room.getAutoPlaybackRevision() != expectedAutoRevision) {
            throw conflict("자동재생 설정 revision이 변경되었습니다.");
        }

        return room;
    }

    private boolean hasMatchingCurrentItem(
            StudyRoom room,
            Instant now
    ) {
        StudyRoomPlaylistItem item = room.getPlaybackItem();

        if (item == null
                || item.getQueueStatus() != StudyRoomQueueStatus.PLAYING) {
            return false;
        }

        var snapshot = room.playbackSnapshot(now);

        boolean active =
                snapshot.status() == StudyRoomPlaybackStatus.PLAYING
                        || snapshot.status() == StudyRoomPlaybackStatus.PAUSED;

        return active && Objects.equals(
                item.getVideoId(),
                snapshot.videoId()
        );
    }

    private void publishSettingsChanged(Long roomId) {
        eventPublisher.publishEvent(
                new StudyRoomAutoPlaybackSettingsChangedEvent(roomId)
        );
    }

    private void publishPlaybackChanged(StudyRoom room) {
        eventPublisher.publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        room.getId(),
                        room.playbackRevision()
                )
        );
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }

    public record FinishCommandResult(
            Long skippedItemId,
            long revision,
            boolean autoPlaybackEnabled
    ) {}
}