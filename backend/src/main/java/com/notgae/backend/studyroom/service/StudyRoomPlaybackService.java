package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;
import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.dto.StudyRoomPlaybackRequests.PlayRequest;
import com.notgae.backend.studyroom.dto.StudyRoomPlaybackRequests.SeekRequest;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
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
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudyRoomPlaybackService {

    private final StudyRoomRepository roomRepository;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final StudyRoomPlaylistItemRepository playlistRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    // =========================================
    // 1. 현재 재생 상태 조회
    // =========================================

    public StudyRoomPlaybackSnapshot getPlayback(
            Long roomId,
            UUID memberId
    ) {
        StudyRoom room = getRoom(roomId);

        validateActive(room);
        validateMember(roomId, memberId);

        return room.playbackSnapshot(clock.instant());
    }

    // =========================================
    // 2. 영상 선택 및 재생
    // =========================================

    @Transactional
    public StudyRoomPlaybackSnapshot play(
            Long roomId,
            UUID memberId,
            PlayRequest request,
            long expectedRevision
    ) {
        // 기존 요청값 검증
        if (request == null
                || request.itemId() == null
                || request.itemId() <= 0
                || request.positionMs() == null
                || request.positionMs() < 0) {
            throw badRequest(
                    "재생 항목과 위치가 올바르지 않습니다."
            );
        }

        // 1. 방 잠금
        StudyRoom room = getRoomForUpdate(roomId);

        // 2. 방장 및 같이보기 권한 확인
        validateControlPermission(room, memberId);

        // 3. 최신 revision 여부 확인
        validateRevision(room, expectedRevision);

        // 4. 현재 방의 재생목록에 있는 영상인지 확인
        StudyRoomPlaylistItem item = playlistRepository
                .findByIdAndRoom_Id(
                        request.itemId(),
                        roomId
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "해당 방의 재생목록 항목을 찾을 수 없습니다."
                        )
                );

        if (item.getQueueStatus() == StudyRoomQueueStatus.QUEUED
                || item.getQueueStatus() == StudyRoomQueueStatus.PLAYING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "대기열 영상은 수동 선택 재생할 수 없습니다. "
                            + "자동재생 시작 API를 사용하세요."
            );
        }

        // 5. 서버 시각 기준으로 재생 시작
        Instant now = clock.instant();

        requireManualPlaybackMode(room);

        room.startPlayback(
                item.getVideoId(),
                request.positionMs(),
                now
        );

        StudyRoomPlaybackSnapshot snapshot =
                room.playbackSnapshot(now);

        // 기존 8-3 이벤트 발행 메서드 재사용
        publishPlaybackChanged(snapshot);

        return snapshot;
    }

    // =========================================
    // 3. 일시정지
    // =========================================

    @Transactional
    public StudyRoomPlaybackSnapshot pause(
            Long roomId,
            UUID memberId,
            long expectedRevision
    ) {
        StudyRoom room = getRoomForUpdate(roomId);
        validateControlPermission(room, memberId);

        validateRevision(room, expectedRevision);

        Instant now = clock.instant();

        requireStatus(
                room,
                now,
                StudyRoomPlaybackStatus.PLAYING,
                "재생 중인 영상만 일시정지할 수 있습니다."
        );

        requireManualPlaybackMode(room);

        rejectQueueManagedPlayback(room);

        room.pausePlayback(now);

        StudyRoomPlaybackSnapshot snapshot =
                room.playbackSnapshot(now);

        publishPlaybackChanged(snapshot);

        return snapshot;
    }

    // =========================================
    // 4. 재개
    // =========================================

    @Transactional
    public StudyRoomPlaybackSnapshot resume(
            Long roomId,
            UUID memberId,
            long expectedRevision
    ) {
        StudyRoom room = getRoomForUpdate(roomId);
        validateControlPermission(room, memberId);

        validateRevision(room, expectedRevision);

        Instant now = clock.instant();

        requireStatus(
                room,
                now,
                StudyRoomPlaybackStatus.PAUSED,
                "일시정지된 영상만 재개할 수 있습니다."
        );

        requireManualPlaybackMode(room);

        rejectQueueManagedPlayback(room);

        room.resumePlayback(now);

        StudyRoomPlaybackSnapshot snapshot =
                room.playbackSnapshot(now);

        publishPlaybackChanged(snapshot);

        return snapshot;
    }

    // =========================================
    // 5. 재생 위치 탐색
    // =========================================

    @Transactional
    public StudyRoomPlaybackSnapshot seek(
            Long roomId,
            UUID memberId,
            SeekRequest request,
            long expectedRevision
    ) {
        if (request == null
                || request.positionMs() == null
                || request.positionMs() < 0) {
            throw badRequest("재생 위치는 0 이상이어야 합니다.");
        }

        StudyRoom room = getRoomForUpdate(roomId);
        validateControlPermission(room, memberId);

        validateRevision(room, expectedRevision);

        Instant now = clock.instant();

        if (room.playbackSnapshot(now).status()
                == StudyRoomPlaybackStatus.STOPPED) {
            throw conflict(
                    "재생 중이거나 일시정지된 영상이 없습니다."
            );
        }

        requireManualPlaybackMode(room);

        rejectQueueManagedPlayback(room);

        room.seekPlayback(request.positionMs(), now);

        StudyRoomPlaybackSnapshot snapshot =
                room.playbackSnapshot(now);

        publishPlaybackChanged(snapshot);

        return snapshot;
    }

    // =========================================
    // 6. 정지
    // =========================================

    @Transactional
    public StudyRoomPlaybackSnapshot stop(
            Long roomId,
            UUID memberId,
            long expectedRevision
    ) {
        StudyRoom room = getRoomForUpdate(roomId);
        validateControlPermission(room, memberId);

        validateRevision(room, expectedRevision);

        long beforeRevision = room.playbackRevision();

        requireManualPlaybackMode(room);

        rejectQueueManagedPlayback(room);

        room.stopPlayback();

        StudyRoomPlaybackSnapshot snapshot =
                room.playbackSnapshot(clock.instant());

        if (snapshot.revision() != beforeRevision) {
            publishPlaybackChanged(snapshot);
        }

        return snapshot;
    }

    // =========================================
    // 내부 검증
    // =========================================

    private StudyRoom getRoom(Long roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.ROOM_NOT_FOUND
                        )
                );
    }

    private StudyRoom getRoomForUpdate(Long roomId) {
        return roomRepository.findByIdForUpdate(roomId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.ROOM_NOT_FOUND
                        )
                );
    }

    private void validateActive(StudyRoom room) {
        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.ROOM_NOT_ACTIVE
            );
        }
    }

    private void validateMember(
            Long roomId,
            UUID memberId
    ) {
        if (!roomMemberRepository.existsByRoomIdAndMemberId(
                roomId,
                memberId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "해당 스터디룸의 가입 회원만 이용할 수 있습니다."
            );
        }
    }

    private void validateControlPermission(
            StudyRoom room,
            UUID memberId
    ) {
        validateActive(room);
        validateMember(room.getId(), memberId);

        if (!room.isOwner(memberId)) {
            throw new BusinessException(
                    ErrorCode.ROOM_OWNER_ONLY
            );
        }

        if (!room.isWatchEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "같이보기가 비활성화되어 있습니다."
            );
        }
    }

    private void requireStatus(
            StudyRoom room,
            Instant now,
            StudyRoomPlaybackStatus expected,
            String message
    ) {
        if (room.playbackSnapshot(now).status() != expected) {
            throw conflict(message);
        }
    }

    private void publishPlaybackChanged(
            StudyRoomPlaybackSnapshot snapshot
    ) {
        eventPublisher.publishEvent(
                new StudyRoomPlaybackChangedEvent(
                        snapshot.roomId(),
                        snapshot.revision()
                )
        );
    }

    private static ResponseStatusException badRequest(
            String message
    ) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    private static ResponseStatusException conflict(
            String message
    ) {
        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }

    private void validateRevision(
            StudyRoom room,
            long expectedRevision
    ) {
        if (expectedRevision < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "재생 상태 revision은 0 이상이어야 합니다."
            );
        }

        long currentRevision = room.playbackRevision();

        if (currentRevision != expectedRevision) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "재생 상태가 변경되었습니다. 최신 상태를 다시 조회하세요."
            );
        }
    }

    private void requireManualPlaybackMode(StudyRoom room) {

        if (room.isAutoPlaybackEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "자동재생 모드에서는 기존 수동 재생 명령을 사용할 수 없습니다."
            );
        }
    }

    private void rejectQueueManagedPlayback(StudyRoom room) {

        if (room.isAutoPlaybackEnabled()
                || room.getPlaybackItem() != null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "대기열 영상은 자동재생 API로 제어해야 합니다."
            );
        }
    }
}