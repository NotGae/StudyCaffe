package com.notgae.backend.studyroom.service;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StudyRoomIdleAutoPlaybackScanService {

    private final JdbcTemplate jdbcTemplate;

    @Transactional(readOnly = true)
    public ScanBatch scanAfter(long afterId, int batchSize) {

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

        return new ScanBatch(
                candidates.size(),
                lastId,
                List.copyOf(candidates)
        );
    }

    public record IdleCandidate(
            Long roomId,
            long expectedRevision
    ) {}

    public record ScanBatch(
            int scannedCount,
            long lastScannedId,
            List<IdleCandidate> candidates
    ) {}
}