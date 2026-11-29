package com.notgae.backend.studysession.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record StudySessionStartRequest(
        @NotNull @Positive Long roomId,
        @Size(max = 40) String subject
) {
    public StudySessionStartRequest(Long roomId) {
        this(roomId, null);
    }
}