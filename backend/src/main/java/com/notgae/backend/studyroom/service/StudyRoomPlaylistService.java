package com.notgae.backend.studyroom.service;

import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.realtime.event.StudyRoomAutoPlaybackSettingsChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaybackChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomPlaylistChangedEvent;
import com.notgae.backend.realtime.event.StudyRoomWatchSettingsChangedEvent;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomPlaylistItem;
import com.notgae.backend.studyroom.domain.StudyRoomQueueStatus;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.dto.StudyRoomPlaylistDtos.*;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistItemRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import com.notgae.backend.studyroom.youtube.ValidatedYoutubeVideo;
import com.notgae.backend.studyroom.youtube.YoutubeVideoMetadataClient;
import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudyRoomPlaylistService {

    private final StudyRoomRepository roomRepository;
    private final StudyRoomMemberRepository roomMemberRepository;
    private final StudyRoomPlaylistItemRepository playlistRepository;
    private final StudyRoomPlaylistAddTxService addTxService;
    private final YoutubeVideoMetadataClient youtubeClient;
    private final JdbcTemplate jdbcTemplate;
    private final ApplicationEventPublisher eventPublisher;
    private final StudyRoomVideoMetadataAttemptLimiter metadataAttemptLimiter;

    private final Clock clock;
    // =========================================
    // 1. 재생목록 조회
    // =========================================

    public PlaylistResponse getPlaylist(
            Long roomId,
            UUID memberId
    ) {
        StudyRoom room = getRoom(roomId);
        validateActive(room);
        validateMember(roomId, memberId);

        return snapshot(room);
    }

    // =========================================
    // 2. 영상 등록
    // =========================================

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public ItemResponse add(
            Long roomId,
            UUID memberId,
            AddRequest request
    ) {

        // 1. 요청 형식 확인
        if (request == null
                || request.url() == null
                || request.url().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "YouTube 영상 URL이 필요합니다."
            );
        }

        // 2. YouTube URL에서 영상 ID 추출
        String videoId = YoutubeVideoIdParser.extract(
                request.url()
        );

        addTxService.preflight(
                roomId,
                memberId,
                videoId
        );

        // 사전 자격 검사를 통과한 회원의 외부 API 요청 시도를 제한한다.
        // 외부 API가 실패하더라도 시도 횟수는 소비된다.
        metadataAttemptLimiter.acquire(memberId);

        // 실제 YouTube Data API 검증
        // DB 트랜잭션 밖에서 실행한다.
        ValidatedYoutubeVideo video =
                youtubeClient.validate(videoId);

        // 메타데이터의 식별자 일치 확인
        if (video == null
                || !videoId.equals(video.videoId())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "YouTube 영상 검증 결과가 일치하지 않습니다."
            );
        }

        // 5. PostgreSQL 방 잠금 + 최종 검증 + 저장
        // 별도 Spring Bean의 @Transactional 메서드
        return addTxService.addValidated(
                roomId,
                memberId,
                video
        );
    }

    // =========================================
    // 3. 영상 삭제
    // =========================================

    @Transactional
    public void delete(
            Long roomId,
            Long itemId,
            UUID memberId
    ) {
        // 모든 대기열 변경과 동일한 방 단위 DB Lock
        StudyRoom room = getMemberRoomForUpdate(
                roomId,
                memberId
        );

        StudyRoomPlaylistItem item = playlistRepository
                .findByIdAndRoom_Id(itemId, roomId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "재생목록 항목을 찾을 수 없습니다."
                        )
                );

        // 1. 권한 검증
        boolean isOwner = room.isOwner(memberId);

        boolean isAdder = item.getAddedBy()
                .getId()
                .equals(memberId);

        if (!isOwner && !isAdder) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "영상을 삭제할 권한이 없습니다."
            );
        }

        // 2. 현재 재생 항목인지 확인
        boolean isCurrentItem =
                room.getPlaybackItem() != null
                        && java.util.Objects.equals(
                        room.getPlaybackItem().getId(),
                        item.getId()
                );

        // 3. 대기 중인 영상만 삭제 허용
        if (isCurrentItem
                || item.getQueueStatus()
                != StudyRoomQueueStatus.QUEUED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "재생 중이거나 종료된 영상은 삭제할 수 없습니다. "
                            + "현재 영상은 방장이 건너뛰기로 처리해야 합니다."
            );
        }

        // 4. QUEUED 영상만 활성 대기열에서 삭제
        playlistRepository.delete(item);

        // 5. 재생목록 변경 이벤트는 정확히 1회
        publishPlaylistChanged(roomId);
    }

    // =========================================
    // 4. 재생목록 순서 변경
    // =========================================

    @Transactional
    public PlaylistResponse reorder(
            Long roomId,
            UUID memberId,
            ReorderRequest request
    ) {
        StudyRoom room = getOwnerRoomForUpdate(
                roomId,
                memberId
        );

        List<StudyRoomPlaylistItem> current =
                playlistRepository
                        .findByRoom_IdOrderBySortOrderAscIdAsc(
                                roomId
                        );

        List<Long> requestedIds = request.itemIds();

        if (requestedIds == null
                || requestedIds.stream().anyMatch(id -> id == null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "재생목록 항목 ID가 필요합니다."
            );
        }

        Map<Long, StudyRoomPlaylistItem> byId =
                new HashMap<>();

        for (StudyRoomPlaylistItem item : current) {
            byId.put(item.getId(), item);
        }

        // 기존 항목 전체를 누락/중복 없이 전달해야 함
        if (requestedIds.size() != current.size()
                || new HashSet<>(requestedIds).size()
                != requestedIds.size()
                || !byId.keySet().equals(
                new HashSet<>(requestedIds)
        )) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "현재 재생목록의 전체 항목 ID를 정확히 전달해야 합니다."
            );
        }

        // PLAYING 항목의 위치 변경은 DB 변경·flush 이전에 차단한다.
        for (int index = 0; index < current.size(); index++) {

            StudyRoomPlaylistItem item = current.get(index);

            if (item.getQueueStatus() != StudyRoomQueueStatus.PLAYING) {
                continue;
            }

            Long requestedId = requestedIds.get(index);

            if (!Objects.equals(item.getId(), requestedId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "현재 재생 중인 영상의 순서는 변경할 수 없습니다."
                );
            }
        }

        // PostgreSQL deferrable UNIQUE 제약 사용.
        // 같은 트랜잭션 안에서 모든 sort_order 변경 후 검사.
        jdbcTemplate.execute(
                "SET CONSTRAINTS uk_room_playlist_sort_order DEFERRED"
        );

        for (int index = 0; index < requestedIds.size(); index++) {

            Long itemId = requestedIds.get(index);

            byId.get(itemId).changeSortOrder(index);
        }

        playlistRepository.flush();

        // 이 시점에서 최종 유일성 확인
        jdbcTemplate.execute(
                "SET CONSTRAINTS uk_room_playlist_sort_order IMMEDIATE"
        );

        publishPlaylistChanged(roomId);

        // 요청한 순서대로 반환
        List<ItemResponse> result = requestedIds.stream()
                .map(id -> ItemResponse.from(byId.get(id)))
                .toList();

        return new PlaylistResponse(
                roomId,
                room.isWatchEnabled(),
                result
        );
    }

    // =========================================
    // 5. 같이보기 ON/OFF 변경
    // =========================================

    @Transactional
    public WatchSettingsResponse changeWatchSettings(
            Long roomId,
            UUID memberId,
            WatchSettingsRequest request
    ) {
        StudyRoom room = getOwnerRoomForUpdate(
                roomId,
                memberId
        );

        if (request == null || request.enabled() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "같이보기 활성화 여부가 필요합니다."
            );
        }

        // 변경 전 상태
        boolean previousWatchEnabled = room.isWatchEnabled();

        long previousPlaybackRevision =
                room.playbackRevision();

        long previousAutoRevision =
                room.getAutoPlaybackRevision();

        // 변경된 도메인 메서드 사용
        room.changeWatchEnabled(
                request.enabled(),
                clock.instant()
        );

        // 1. 같이보기 ON/OFF 변경 알림
        if (previousWatchEnabled != room.isWatchEnabled()) {
            eventPublisher.publishEvent(
                    new StudyRoomWatchSettingsChangedEvent(
                            roomId,
                            room.isWatchEnabled()
                    )
            );
        }

        // 2. 자동재생 설정 변경 알림
        if (previousAutoRevision
                != room.getAutoPlaybackRevision()) {

            eventPublisher.publishEvent(
                    new StudyRoomAutoPlaybackSettingsChangedEvent(
                            roomId
                    )
            );
        }

        // 3. 실제 영상 재생 상태 변경 알림
        if (previousPlaybackRevision != room.playbackRevision()) {
            publishPlaybackChanged(room);
        }

        return new WatchSettingsResponse(
                roomId,
                room.isWatchEnabled()
        );
    }


    /**
     * 방 단위 비관적 락을 획득한 후
     * 활성 상태와 회원 자격을 확인한다.
     */
    private StudyRoom getMemberRoomForUpdate(
            Long roomId,
            UUID memberId
    ) {
        StudyRoom room = getRoomForUpdate(roomId);

        validateActive(room);
        validateMember(roomId, memberId);

        return room;
    }

    /**
     * 회원 자격까지 확인한 후 방장 권한을 검사한다.
     * 기존 검증 순서를 변경하지 않는다.
     */
    private StudyRoom getOwnerRoomForUpdate(
            Long roomId,
            UUID memberId
    ) {
        StudyRoom room = getMemberRoomForUpdate(
                roomId,
                memberId
        );

        validateOwner(room, memberId);

        return room;
    }

    // =========================================
    // 내부 메서드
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

    private void validateOwner(
            StudyRoom room,
            UUID memberId
    ) {
        if (!room.isOwner(memberId)) {
            throw new BusinessException(
                    ErrorCode.ROOM_OWNER_ONLY
            );
        }
    }

    private PlaylistResponse snapshot(StudyRoom room) {

        List<ItemResponse> items = playlistRepository
                .findByRoom_IdOrderBySortOrderAscIdAsc(
                        room.getId()
                )
                .stream()
                .map(ItemResponse::from)
                .toList();

        return new PlaylistResponse(
                room.getId(),
                room.isWatchEnabled(),
                items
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

    private void publishPlaylistChanged(Long roomId) {
        eventPublisher.publishEvent(
                new StudyRoomPlaylistChangedEvent(roomId)
        );
    }
}