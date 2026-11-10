package com.notgae.backend.studyroom.dto;

import jakarta.validation.constraints.NotBlank;

public record StudyRoomPasswordChangeRequest(

        @NotBlank
        String newPassword
) {
}