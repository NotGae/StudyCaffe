package com.notgae.backend.studyroom.service;

import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomPlaybackSnapshot;
import com.notgae.backend.studyroom.domain.StudyRoomPlaybackStatus;
import com.notgae.backend.studyroom.domain.StudyRoomPlaylistItem;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.domain.StudyRoomQueueStatus;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StudyRoomPlaybackScanService  {

    private final StudyRoomRepository roomRepository;
    private final Clock clock;
    private final JdbcTemplate jdbcTemplate;

    /**
     * 읽기 전용 후보 조회.
     *
     * 여기서는 DB 락을 획득하지 않는다.
     * 실제 완료 처리는 FinishService가 다시 검증한다.
     */
    @Transactional(readOnly = true)
    public ScanBatch scanAfter(
            long afterId,
            int batchSize
    ) {

        if (afterId < 0) {
            throw new IllegalArgumentException(
                    "afterId는 0 이상이어야 합니다."
            );
        }

        if (batchSize < 1 || batchSize > 1_000) {
            throw new IllegalArgumentException(
                    "batchSize는 1~1000이어야 합니다."
            );
        }

        List<StudyRoom> rooms =
                roomRepository.findPlaybackItemRoomsAfter(
                        afterId,
                        StudyRoomStatus.ACTIVE,
                        PageRequest.of(0, batchSize)
                );

        if (rooms.isEmpty()) {
            return new ScanBatch(
                    0,
                    afterId,
                    List.of()
            );
        }

        Instant now = Instant.now(clock);

        List<DuePlayback> duePlaybacks =
                new ArrayList<>();

        for (StudyRoom room : rooms) {

            StudyRoomPlaylistItem item =
                    room.getPlaybackItem();

            if (item == null) {
                continue;
            }

            if (item.getQueueStatus()
                    != StudyRoomQueueStatus.PLAYING) {
                continue;
            }

            Long durationMs = item.getDurationMs();

            if (durationMs == null || durationMs <= 0) {
                continue;
            }

            StudyRoomPlaybackSnapshot snapshot =
                    room.playbackSnapshot(now);

            // PAUSED / STOPPED 제외
            if (snapshot.status()
                    != StudyRoomPlaybackStatus.PLAYING) {
                continue;
            }

            // 서버 재생 정보와 연결 영상이 다르면 제외
            if (!Objects.equals(
                    snapshot.videoId(),
                    item.getVideoId()
            )) {
                continue;
            }

            if (snapshot.currentPositionMs() < durationMs) {
                continue;
            }

            duePlaybacks.add(
                    new DuePlayback(
                            room.getId(),
                            item.getId(),
                            room.playbackRevision()
                    )
            );
        }

        Long lastScannedId =
                rooms.get(rooms.size() - 1).getId();

        return new ScanBatch(
                rooms.size(),
                lastScannedId,
                List.copyOf(duePlaybacks)
        );
    }

    public record DuePlayback(
            Long roomId,
            Long itemId,
            long expectedRevision
    ) {}

    public record ScanBatch(
            int scannedCount,
            long lastScannedId,
            List<DuePlayback> duePlaybacks
    ) {}


    /**
     * 자동재생 가능한 유휴 방 후보를 조회한다.
     * 실제 시작 여부는 방장 온라인 검사와 DB 잠금 이후 결정한다.
     */
    @Transactional(readOnly = true)
    public IdleScanBatch scanIdleAfter(long afterId, int batchSize) {
        if (afterId < 0 || batchSize < 1 || batchSize > 1000) {
            throw new IllegalArgumentException(
                    "스캔 범위가 올바르지 않습니다."
            );
        }

        List<IdleCandidate> candidates = jdbcTemplate.query(
                """
                SELECT
                    r.id AS room_id,
                    r.playback_revision
                FROM study_rooms r
                WHERE r.id > ?
                  AND r.status = 'ACTIVE'
                  AND r.watch_enabled = true
                  AND r.auto_playback_enabled = true
                  AND r.playback_status = 'STOPPED'
                  AND r.playback_item_id IS NULL
                  AND EXISTS (
                      SELECT 1
                      FROM study_room_playlist_items i
                      WHERE i.room_id = r.id
                        AND i.queue_status = 'QUEUED'
                  )
                ORDER BY r.id ASC
                LIMIT ?
                """,
                (rs, rowNum) -> new IdleCandidate(
                        rs.getLong("room_id"),
                        rs.getLong("playback_revision")
                ),
                afterId,
                batchSize
        );

        long lastId = candidates.isEmpty()
                ? afterId
                : candidates.getLast().roomId();

        return new IdleScanBatch(
                candidates.size(),
                lastId,
                List.copyOf(candidates)
        );
    }

    public record IdleCandidate(
            Long roomId,
            long expectedRevision
    ) {}

    public record IdleScanBatch(
            int scannedCount,
            long lastScannedId,
            List<IdleCandidate> candidates
    ) {}
}