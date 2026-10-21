package com.notgae.backend.realtime.presence.dto;

import java.util.List;
import java.util.UUID;

public record StudyRoomPresenceResponse(
        Long roomId,
        long version,
        List<UUID> onlineMemberIds,
        int onlineCount
) {
    public StudyRoomPresenceResponse {
        onlineMemberIds = List.copyOf(onlineMemberIds);
    }
}
