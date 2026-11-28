package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.studyroom.dto.StudyRoomBanListResponse;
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

    @Operation(
            summary = "스터디룸 회원 차단",
            description = """
                    방장만 사용할 수 있습니다.
                    현재 가입 중인 회원은 자동 강퇴되며,
                    활성 공부 세션은 시간 정산 후 종료됩니다.
                    차단된 회원은 해당 스터디룸에 재가입할 수 없습니다.
                    """
    )
    @ApiResponse(responseCode = "204", description = "회원 차단 성공")
    @PostMapping("/{roomId}/bans/{memberId}")
    public ResponseEntity<Void> ban(
            @AuthenticationPrincipal CustomOAuth2User authentication,
            @PathVariable Long roomId,
            @PathVariable UUID memberId
    ) {
        moderationService.ban(roomId, authentication.getMemberId(), memberId);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "스터디룸 회원 차단 해제",
            description = """
                    방장만 사용할 수 있습니다.
                    차단을 해제해도 회원이 자동으로 재가입하지는 않습니다.
                    """
    )
    @ApiResponse(responseCode = "204", description = "회원 차단 해제 성공")
    @DeleteMapping("/{roomId}/bans/{memberId}")
    public ResponseEntity<Void> unban(
            @AuthenticationPrincipal CustomOAuth2User authentication,
            @PathVariable Long roomId,
            @PathVariable UUID memberId
    ) {
        moderationService.unban(roomId, authentication.getMemberId(), memberId);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "스터디룸 차단 회원 목록 조회",
            description = "방장만 차단 회원 목록을 조회할 수 있습니다."
    )
    @ApiResponse(responseCode = "200", description = "차단 회원 목록 조회 성공")
    @GetMapping("/{roomId}/bans")
    public ResponseEntity<StudyRoomBanListResponse> getBans(
            @AuthenticationPrincipal CustomOAuth2User authentication,
            @PathVariable Long roomId
    ) {
        return ResponseEntity.ok(
                moderationService.getBans(roomId, authentication.getMemberId())
        );
    }
}