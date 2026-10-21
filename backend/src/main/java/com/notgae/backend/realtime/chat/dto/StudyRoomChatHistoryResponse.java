package com.notgae.backend.realtime.chat.dto;

import java.util.List;

public record StudyRoomChatHistoryResponse(
        List<StudyRoomChatMessageResponse> messages,
        Long nextCursor,
        boolean hasNext
) {
}
