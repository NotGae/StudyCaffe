package com.notgae.backend.studyroom.dto;

import com.notgae.backend.studyroom.domain.StudyRoomVisibility;
import jakarta.validation.constraints.NotNull;

public record StudyRoomVisibilityChangeRequest(

        @NotNull
        StudyRoomVisibility visibility,

        String password
) {
}