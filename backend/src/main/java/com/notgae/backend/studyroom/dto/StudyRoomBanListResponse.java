package com.notgae.backend.studyroom.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StudyRoomBanListResponse(
        Long roomId,
        List<BannedMember> members
) {
    public record BannedMember(
            UUID memberId,
            String name,
            Instant bannedAt
    ) {
    }
}