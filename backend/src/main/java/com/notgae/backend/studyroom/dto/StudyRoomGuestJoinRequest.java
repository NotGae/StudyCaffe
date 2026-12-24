package com.notgae.backend.studyroom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StudyRoomGuestJoinRequest(
        @NotBlank(message = "닉네임을 입력해 주세요.")
        @Size(max = 20, message = "게스트 닉네임은 최대 20자까지 입력할 수 있습니다.")
        String nickname,

        String password
) {
}
