package com.notgae.backend.studyroom.service;

import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomVisibility;
import com.notgae.backend.studyroom.repository.StudyRoomPlaylistItemRepository;
import com.notgae.backend.studyroom.youtube.ValidatedYoutubeVideo;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StudyRoomVideoRequestLimiter {

    private final StudyRoomPlaylistItemRepository playlistRepository;
    private final JdbcTemplate jdbcTemplate;

    // ========================================
    // 1. 영상 길이 검증
    // 외부 YouTube API 호출 직후 사용 가능
    // ========================================

    public void validateDuration(
            StudyRoomVisibility visibility,
            ValidatedYoutubeVideo video
    ) {
        Objects.requireNonNull(video);

        StudyRoomVideoRequestPolicy
                .from(visibility)
                .validateDuration(video.durationMs());
    }

    // ========================================
    // 2. 최종 신청 제한 검증
    //
    // 전제:
    // 호출자가 study_rooms 행을
    // findByIdForUpdate()로 잠근 상태여야 함.
    // ========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void validateLocked(
            StudyRoom room,
            UUID memberId,
            ValidatedYoutubeVideo video,
            Instant now
    ) {

        Objects.requireNonNull(room);
        Objects.requireNonNull(memberId);
        Objects.requireNonNull(video);
        Objects.requireNonNull(now);

        StudyRoomVideoRequestPolicy policy =
                StudyRoomVideoRequestPolicy.from(
                        room.getVisibility()
                );

        Long roomId = room.getId();

        // QUEUED + PLAYING 전체
        long roomItemCount =
                playlistRepository.countByRoom_Id(roomId);

        // 특정 회원의 QUEUED + PLAYING 전체
        long memberItemCount =
                playlistRepository.countByRoom_IdAndAddedBy_Id(
                        roomId,
                        memberId
                );

        Instant lastAcceptedAt =
                findLastAcceptedAt(roomId, memberId);

        policy.validate(
                video.durationMs(),
                roomItemCount,
                memberItemCount,
                lastAcceptedAt,
                now
        );
    }

    // ========================================
    // 3. 마지막 성공 신청 시각 조회
    // ========================================

    private Instant findLastAcceptedAt(
            Long roomId,
            UUID memberId
    ) {

        List<Instant> results = jdbcTemplate.query(
                """
                SELECT last_accepted_at
                FROM study_room_video_request_cooldowns
                WHERE room_id = ?
                  AND member_id = ?
                """,
                (rs, rowNum) ->
                        rs.getObject(
                                "last_accepted_at",
                                OffsetDateTime.class
                        ).toInstant(),
                roomId,
                memberId
        );

        return results.isEmpty()
                ? null
                : results.get(0);
    }

    // ========================================
    // 4. 성공한 신청 시각 기록
    //
    // 반드시 영상 INSERT와 같은 트랜잭션!
    // ========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordAcceptedLocked(
            Long roomId,
            UUID memberId,
            Instant acceptedAt
    ) {

        Objects.requireNonNull(roomId);
        Objects.requireNonNull(memberId);
        Objects.requireNonNull(acceptedAt);

        OffsetDateTime timestamp =
                OffsetDateTime.ofInstant(
                        acceptedAt,
                        ZoneOffset.UTC
                );

        jdbcTemplate.update(
                """
                INSERT INTO study_room_video_request_cooldowns (
                    room_id,
                    member_id,
                    last_accepted_at
                )
                VALUES (?, ?, ?)

                ON CONFLICT (room_id, member_id)
                DO UPDATE SET
                    last_accepted_at = GREATEST(
                        study_room_video_request_cooldowns.last_accepted_at,
                        EXCLUDED.last_accepted_at
                    )
                """,
                roomId,
                memberId,
                timestamp
        );
    }

    // YouTube API 호출 전 사전 검사
// 이 검사는 DB Lock 없이 수행하므로
// 최종 판정이 아니라 빠른 거부를 위한 검사다.
    public void validatePreflight(
            StudyRoom room,
            UUID memberId,
            Instant now
    ) {

        Objects.requireNonNull(room);
        Objects.requireNonNull(memberId);
        Objects.requireNonNull(now);

        StudyRoomVideoRequestPolicy policy =
                StudyRoomVideoRequestPolicy.from(
                        room.getVisibility()
                );

        Long roomId = room.getId();

        long roomItemCount =
                playlistRepository.countByRoom_Id(roomId);

        long memberItemCount =
                playlistRepository.countByRoom_IdAndAddedBy_Id(
                        roomId,
                        memberId
                );

        Instant lastAcceptedAt =
                findLastAcceptedAt(roomId, memberId);

        policy.validateCapacity(
                roomItemCount,
                memberItemCount
        );

        policy.validateInterval(
                lastAcceptedAt,
                now
        );
    }
}