package com.notgae.backend.studysession.dto;

import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionStatus;

import java.time.Instant;
import java.util.UUID;

public record StudySessionResponse(
        Long id,
        Long roomId,
        UUID memberId,
        StudySessionStatus status,
        Instant startedAt,
        Instant lastResumedAt,
        Instant endedAt,
        long accumulatedSeconds,
        long currentStudySeconds
) {
    public static StudySessionResponse from(StudySession session, Instant now) {
        return new StudySessionResponse(
                session.getId(),
                session.getRoom().getId(),
                session.getMember().getId(),
                session.getStatus(),
                session.getStartedAt(),
                session.getLastResumedAt(),
                session.getEndedAt(),
                session.getAccumulatedSeconds(),
                session.getCurrentStudySeconds(now)
        );
    }
}