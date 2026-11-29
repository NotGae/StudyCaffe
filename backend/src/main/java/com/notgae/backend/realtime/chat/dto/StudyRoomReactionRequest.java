package com.notgae.backend.realtime.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record StudyRoomReactionRequest(
        @NotNull UUID targetMemberId,
        @NotBlank String emoji
) {
}
