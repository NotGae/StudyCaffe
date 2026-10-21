package com.notgae.backend.realtime.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StudyRoomChatSendRequest(

        @NotBlank(message = "채팅 내용을 입력해주세요.")
        @Size(
                max = 500,
                message = "채팅은 최대 500자까지 가능합니다."
        )
        String content

) {
}
