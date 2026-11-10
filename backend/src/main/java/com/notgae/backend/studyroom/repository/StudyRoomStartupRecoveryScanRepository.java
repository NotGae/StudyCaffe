package com.notgae.backend.studyroom.repository;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class StudyRoomStartupRecoveryScanRepository {

    private final JdbcTemplate jdbcTemplate;

    /**
     * 복구가 필요한 방 ID만 조회한다.
     *
     * ID 기반 커서 페이지네이션.
     * OFFSET을 사용하지 않으므로 대량 데이터에서도
     * 앞 페이지를 반복해서 건너뛰지 않는다.
     */
    public List<Long> scanAfter(
            long afterRoomId,
            int batchSize
    ) {
        if (afterRoomId < 0) {
            throw new IllegalArgumentException(
                    "afterRoomId는 0 이상이어야 합니다."
            );
        }

        if (batchSize < 1 || batchSize > 1000) {
            throw new IllegalArgumentException(
                    "batchSize는 1~1000이어야 합니다."
            );
        }

        return jdbcTemplate.queryForList(
                """
                SELECT r.id
                FROM study_rooms r
                WHERE r.id > ?
                  AND r.status = 'ACTIVE'
                  AND (
                      r.playback_status = 'PLAYING'
                      OR r.auto_playback_enabled = true
                  )
                ORDER BY r.id ASC
                LIMIT ?
                """,
                Long.class,
                afterRoomId,
                batchSize
        );
    }
}