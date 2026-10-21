package com.notgae.backend.realtime.chat.dto;

import com.notgae.backend.realtime.chat.domain.StudyRoomChatMessage;

import java.time.Instant;
import java.util.UUID;

public record StudyRoomChatMessageResponse(
        Long id,
        Long roomId,
        UUID senderId,
        String senderName,
        String content,
        Instant createdAt
) {

    public static StudyRoomChatMessageResponse from(
            StudyRoomChatMessage message
    ) {
        return new StudyRoomChatMessageResponse(
                message.getId(),
                message.getRoom().getId(),
                message.getSender().getId(),
                message.getSender().getName(),
                message.getContent(),
                message.getCreatedAt()
        );
    }
}
