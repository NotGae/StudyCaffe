package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.studyroom.service.StudyRoomModerationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(
        name = "StudyRoomModeration",
        description = "스터디룸 방장 관리 API"
)
@RestController
@RequestMapping("/api/study-rooms")
@RequiredArgsConstructor
public class StudyRoomModerationController {

    private final StudyRoomModerationService moderationService;

    @Operation(
            summary = "스터디룸 회원 강퇴",
            description = "방장만 사용 가능하며, 강퇴된 회원은 재가입할 수 있습니다."
    )
    @ApiResponse(
            responseCode = "204",
            description = "강퇴 성공"
    )
    @PostMapping("/{roomId}/members/{targetMemberId}/kick")
    public ResponseEntity<Void> kick(
            @AuthenticationPrincipal CustomOAuth2User authentication,
            @PathVariable Long roomId,
            @PathVariable UUID targetMemberId
    ) {

        UUID ownerId = authentication.getMemberId();

        moderationService.kick(
                roomId,
                ownerId,
                targetMemberId
        );

        return ResponseEntity.noContent().build();
    }
}