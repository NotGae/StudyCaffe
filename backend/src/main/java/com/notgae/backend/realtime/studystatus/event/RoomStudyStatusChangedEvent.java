package com.notgae.backend.realtime.studystatus.event;

import com.notgae.backend.realtime.studystatus.dto.RoomMemberStudyStatus;

import java.time.Instant;

public record RoomStudyStatusChangedEvent(
        Long roomId,
        Instant occurredAt,
        RoomMemberStudyStatus member
) {
}