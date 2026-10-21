package com.notgae.backend.studysession.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StudySessionStartRequest(
        @NotNull @Positive Long roomId
) {
}