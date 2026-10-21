package com.notgae.backend.realtime.studystatus.dto;

import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.dto.StudySessionResponse;

import java.time.Instant;
import java.util.UUID;

public record RoomMemberStudyStatus(
        UUID memberId,
        Long sessionId,
        RoomStudyState status,
        long accumulatedSeconds,
        Instant lastResumedAt
) {

    public static RoomMemberStudyStatus idle(UUID memberId) {
        return new RoomMemberStudyStatus(
                memberId,
                null,
                RoomStudyState.IDLE,
                0L,
                null
        );
    }

    public static RoomMemberStudyStatus from(
            StudySessionResponse response
    ) {
        if (response.status() == StudySessionStatus.COMPLETED) {
            return idle(response.memberId());
        }

        return new RoomMemberStudyStatus(
                response.memberId(),
                response.id(),
                toRoomState(response.status()),
                response.accumulatedSeconds(),
                response.lastResumedAt()
        );
    }

    public static RoomMemberStudyStatus fromActiveSession(
            StudySession session
    ) {
        return new RoomMemberStudyStatus(
                session.getMember().getId(),
                session.getId(),
                toRoomState(session.getStatus()),
                session.getAccumulatedSeconds(),
                session.getLastResumedAt()
        );
    }

    private static RoomStudyState toRoomState(
            StudySessionStatus status
    ) {
        return switch (status) {
            case STUDYING -> RoomStudyState.STUDYING;
            case PAUSED -> RoomStudyState.PAUSED;
            case COMPLETED -> throw new IllegalArgumentException(
                    "완료된 세션은 활성 공부 상태가 아닙니다."
            );
        };
    }
}
