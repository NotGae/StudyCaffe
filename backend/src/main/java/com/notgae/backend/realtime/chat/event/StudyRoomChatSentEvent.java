package com.notgae.backend.realtime.chat.event;

import com.notgae.backend.realtime.chat.dto.StudyRoomChatMessageResponse;

public record StudyRoomChatSentEvent(
        Long roomId,
        StudyRoomChatMessageResponse message
) {
}
