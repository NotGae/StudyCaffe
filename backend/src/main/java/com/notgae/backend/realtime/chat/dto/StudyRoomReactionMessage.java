package com.notgae.backend.realtime.chat.dto;

import java.util.UUID;

public record StudyRoomReactionMessage(
        Long roomId,
        UUID senderId,
        UUID targetMemberId,
        String emoji
) {
}
