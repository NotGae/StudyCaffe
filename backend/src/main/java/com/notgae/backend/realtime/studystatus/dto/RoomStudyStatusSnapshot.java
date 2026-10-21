package com.notgae.backend.realtime.studystatus.dto;

import java.time.Instant;
import java.util.List;

public record RoomStudyStatusSnapshot(
        Long roomId,
        Instant serverTime,
        List<RoomMemberStudyStatus> members
) {
    public RoomStudyStatusSnapshot {
        members = List.copyOf(members);
    }
}
