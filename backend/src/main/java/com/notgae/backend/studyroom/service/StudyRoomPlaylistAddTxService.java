package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.event.StudyRoomPlaylistChangedEvent;

import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomPlaylistItem;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;

import com.notgae.backend.studyroom.dto.StudyRoomPlaylistDtos.ItemResponse;

import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistItemRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import com.notgae.backend.studyroom.youtube.ValidatedYoutubeVideo;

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
public class StudyRoomPlaylistAddTxService {

    private final StudyRoomRepository roomRepository;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final StudyRoomPlaylistItemRepository playlistRepository;
    private final MemberRepository memberRepository;

    private final StudyRoomVideoRequestLimiter requestLimiter;
    private final ApplicationEventPublisher eventPublisher;

    private final Clock clock;

    // =========================================
    // 1. YouTube API 호출 전 사전 검사
    // =========================================

    @Transactional(readOnly = true)
    public void preflight(
            Long roomId,
            UUID memberId,
            String videoId
    ) {

        StudyRoom room = roomRepository.findById(roomId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.ROOM_NOT_FOUND
                        )
                );

        validateEligibility(room, roomId, memberId);

        validateDuplicate(roomId, videoId);

        requestLimiter.validatePreflight(
                room,
                memberId,
                Instant.now(clock)
        );
    }

    // =========================================
    // 2. 실제 영상 등록
    // =========================================

    @Transactional
    public ItemResponse addValidated(
            Long roomId,
            UUID memberId,
            ValidatedYoutubeVideo video
    ) {

        // 가장 먼저 방 단위 비관적 락 획득
        StudyRoom room = roomRepository
                .findByIdForUpdate(roomId)
                .orElseThrow(() ->
                        new BusinessException(
                                ErrorCode.ROOM_NOT_FOUND
                        )
                );

        // API 호출 중 방 상태가 변경됐을 수 있으므로
        // 모든 조건을 다시 검증한다.
        validateEligibility(room, roomId, memberId);

        validateDuplicate(roomId, video.videoId());

        // 락 획득 이후 현재 시각 확정
        Instant acceptedAt = Instant.now(clock);

        requestLimiter.validateLocked(
                room,
                memberId,
                video,
                acceptedAt
        );

        // =====================================
        // 다음 FIFO 순서 계산
        // =====================================

        Long maxOrder =
                playlistRepository.findMaxSortOrderByRoomId(
                        roomId
                );

        if (Long.valueOf(Long.MAX_VALUE).equals(maxOrder)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "재생목록 순서를 더 이상 증가시킬 수 없습니다."
            );
        }

        long nextOrder = maxOrder == null
                ? 0L
                : maxOrder + 1L;

        var member = memberRepository.getReferenceById(
                memberId
        );

        // =====================================
        // QUEUED 영상 엔티티 생성
        // =====================================

        StudyRoomPlaylistItem item =
                StudyRoomPlaylistItem.of(
                        room,
                        member,
                        video.videoId(),
                        nextOrder
                );

        item.setValidatedMetadata(
                video.durationMs(),
                video.title(),
                video.channelTitle()
        );

        StudyRoomPlaylistItem saved =
                playlistRepository.saveAndFlush(item);

        // =====================================
        // 마지막 성공 신청 시각 저장
        // 같은 트랜잭션에서 실행
        // =====================================

        requestLimiter.recordAcceptedLocked(
                roomId,
                memberId,
                acceptedAt
        );

        // =====================================
        // 재생목록 변경 이벤트
        // 기존 AFTER_COMMIT 리스너 사용
        // =====================================

        eventPublisher.publishEvent(
                new StudyRoomPlaylistChangedEvent(roomId)
        );

        return ItemResponse.from(saved);
    }

    // =========================================
    // 공통 자격 검사
    // =========================================

    private void validateEligibility(
            StudyRoom room,
            Long roomId,
            UUID memberId
    ) {

        if (room.getStatus() != StudyRoomStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.ROOM_NOT_ACTIVE
            );
        }

        if (!roomMemberRepository.existsByRoomIdAndMemberId(
                roomId,
                memberId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "해당 스터디룸의 가입 회원만 이용할 수 있습니다."
            );
        }

        if (!room.isWatchEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "같이보기가 비활성화되어 있습니다."
            );
        }
    }

    // =========================================
    // 활성 대기열 중복 검사
    // =========================================

    private void validateDuplicate(
            Long roomId,
            String videoId
    ) {

        if (playlistRepository.existsByRoom_IdAndVideoId(
                roomId,
                videoId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "이미 재생목록에 등록된 영상입니다."
            );
        }
    }
}