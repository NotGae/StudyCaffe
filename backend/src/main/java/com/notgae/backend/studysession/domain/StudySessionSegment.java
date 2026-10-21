
package com.notgae.backend.studysession.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "study_session_segments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StudySessionSegment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private StudySession session;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at", nullable = false)
    private Instant endedAt;

    private StudySessionSegment(
            StudySession session,
            Instant startedAt,
            Instant endedAt
    ) {
        this.session = Objects.requireNonNull(session);
        this.startedAt = Objects.requireNonNull(startedAt);
        this.endedAt = Objects.requireNonNull(endedAt);

        if (!endedAt.isAfter(startedAt)) {
            throw new IllegalArgumentException(
                    "공부 종료 시간은 시작 시간 이후여야 합니다."
            );
        }
    }

    public static StudySessionSegment of(
            StudySession session,
            Instant startedAt,
            Instant endedAt
    ) {
        return new StudySessionSegment(
                session, startedAt, endedAt
        );
    }
}
