package com.notgae.backend.studysession.domain;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.studyroom.domain.StudyRoom;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(
        name = "study_sessions",
        indexes = {
                @Index(
                        name = "idx_sessions_member_started",
                        columnList = "member_id, started_at"
                ),
                @Index(
                        name = "idx_sessions_room_started",
                        columnList = "room_id, started_at"
                )
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StudySession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private StudyRoom room;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudySessionStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "last_resumed_at")
    private Instant lastResumedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "accumulated_seconds", nullable = false)
    private Long accumulatedSeconds = 0L;

    @Column(length = 40)
    private String subject;

    @Version
    private Long version;

    @Builder
    private StudySession(
            Member member,
            StudyRoom room,
            Instant now,
            String subject
    ) {
        this.member = member;
        this.room = room;
        this.status = StudySessionStatus.STUDYING;
        this.startedAt = now;
        this.lastResumedAt = now;
        this.subject = normalizeSubject(subject);
    }

    private static String normalizeSubject(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public void pause(Instant now) {
        validateStatus(StudySessionStatus.STUDYING);

        accumulate(now);

        this.status = StudySessionStatus.PAUSED;
        this.lastResumedAt = null;
    }

    public void resume(Instant now) {
        validateStatus(StudySessionStatus.PAUSED);

        this.status = StudySessionStatus.STUDYING;
        this.lastResumedAt = now;
    }

    public void finish(Instant now) {
        if (this.status == StudySessionStatus.COMPLETED) {
            throw new IllegalStateException(
                    "이미 종료된 공부 세션입니다."
            );
        }

        if (this.status == StudySessionStatus.STUDYING) {
            accumulate(now);
        }

        this.status = StudySessionStatus.COMPLETED;
        this.lastResumedAt = null;
        this.endedAt = now;
    }

    public long getCurrentStudySeconds(Instant now) {
        if (this.status != StudySessionStatus.STUDYING) {
            return accumulatedSeconds;
        }

        return accumulatedSeconds +
                calculateElapsedSeconds(lastResumedAt, now);
    }

    private void accumulate(Instant now) {
        this.accumulatedSeconds +=
                calculateElapsedSeconds(lastResumedAt, now);
    }

    private long calculateElapsedSeconds(
            Instant from,
            Instant to
    ) {
        if (from == null || to.isBefore(from)) {
            throw new IllegalArgumentException(
                    "유효하지 않은 시간 범위입니다."
            );
        }

        return Duration.between(from, to).getSeconds();
    }

    private void validateStatus(StudySessionStatus expected) {
        if (this.status != expected) {
            throw new IllegalStateException(
                    "현재 상태에서는 실행할 수 없는 동작입니다."
            );
        }
    }
}
