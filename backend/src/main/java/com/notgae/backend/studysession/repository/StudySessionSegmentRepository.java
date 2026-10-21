
package com.notgae.backend.studysession.repository;

import com.notgae.backend.studysession.domain.StudySessionSegment;
import com.notgae.backend.studysession.repository.projection.DailyStudyTimeProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface StudySessionSegmentRepository
        extends JpaRepository<StudySessionSegment, Long> {


    @Query(value = """
        SELECT
            TO_CHAR(days.day_local, 'YYYY-MM-DD')
                AS "studyDate",

            CAST(
                COALESCE(
                    SUM(
                        FLOOR(
                            EXTRACT(EPOCH FROM (
                                LEAST(
                                    seg.ended_at,
                                    (days.day_local + INTERVAL '1 day')
                                        AT TIME ZONE 'Asia/Seoul'
                                ) - seg.started_at
                            ))
                        )
                        -
                        FLOOR(
                            EXTRACT(EPOCH FROM (
                                GREATEST(
                                    seg.started_at,
                                    days.day_local
                                        AT TIME ZONE 'Asia/Seoul'
                                ) - seg.started_at
                            ))
                        )
                    ) FILTER (
                        WHERE seg.session_id IS NOT NULL
                    ),
                    0
                ) AS BIGINT
            ) AS "studySeconds"

        FROM generate_series(
            CAST(:startDate AS timestamp),
            CAST(:endDate AS timestamp),
            INTERVAL '1 day'
        ) AS days(day_local)

        LEFT JOIN (
            SELECT
                s.session_id,
                s.started_at,
                s.ended_at
            FROM study_session_segments s
            JOIN study_sessions ss
                ON ss.id = s.session_id
            WHERE ss.member_id = :memberId
              AND s.started_at <
                  (
                      (CAST(:endDate AS timestamp)
                          + INTERVAL '1 day')
                      AT TIME ZONE 'Asia/Seoul'
                  )
              AND s.ended_at >
                  (
                      CAST(:startDate AS timestamp)
                      AT TIME ZONE 'Asia/Seoul'
                  )
        ) seg
            ON seg.started_at <
                (
                    (days.day_local + INTERVAL '1 day')
                    AT TIME ZONE 'Asia/Seoul'
                )
           AND seg.ended_at >
                (
                    days.day_local
                    AT TIME ZONE 'Asia/Seoul'
                )

        GROUP BY days.day_local
        ORDER BY days.day_local
        """, nativeQuery = true)
    List<DailyStudyTimeProjection> sumStudySecondsByDay(
            @Param("memberId") UUID memberId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    List<StudySessionSegment> findBySessionId(Long sessionId);
}
