package com.notgae.backend.studyroom.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public final class StudyRoomPlaybackRequests {

    private StudyRoomPlaybackRequests() {}

    public record PlayRequest(
            @NotNull @Positive Long itemId,
            @NotNull @PositiveOrZero Long positionMs
    ) {}

    public record SeekRequest(
            @NotNull @PositiveOrZero Long positionMs
    ) {}
}