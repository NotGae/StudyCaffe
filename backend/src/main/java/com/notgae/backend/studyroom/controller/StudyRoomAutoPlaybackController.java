
package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.studyroom.dto.StudyRoomAutoPlaybackResponse;
import com.notgae.backend.studyroom.service.StudyRoomAutoPlaybackControlService;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Validated
@RequestMapping("/api/study-rooms/{roomId}/auto-playback")
public class StudyRoomAutoPlaybackController {

    private final StudyRoomAutoPlaybackControlService controlService;

    // =========================================
    // 1. 자동재생 상태 조회
    // =========================================

    @GetMapping
    public StudyRoomAutoPlaybackResponse get(
            @PathVariable @Positive Long roomId,
            @AuthenticationPrincipal CustomOAuth2User user
    ) {
        return controlService.get(
                roomId,
                memberId(user)
        );
    }

    // =========================================
    // 2. 자동재생 시작 / 재개
    // =========================================

    @PostMapping("/start")
    public StudyRoomAutoPlaybackResponse start(
            @PathVariable @Positive Long roomId,
            @AuthenticationPrincipal CustomOAuth2User user,

            @RequestHeader("X-Playback-Revision")
            @Min(0) long expectedRevision,

            @RequestHeader("X-Auto-Playback-Revision")
            @Min(0) long expectedAutoRevision
    ) {
        return controlService.start(
                roomId,
                memberId(user),
                expectedRevision,
                expectedAutoRevision
        );
    }

    // =========================================
    // 3. 자동재생 중지
    // =========================================

    @PostMapping("/stop")
    public StudyRoomAutoPlaybackResponse stop(
            @PathVariable @Positive Long roomId,
            @AuthenticationPrincipal CustomOAuth2User user,

            @RequestHeader("X-Playback-Revision")
            @Min(0) long expectedRevision,

            @RequestHeader("X-Auto-Playback-Revision")
            @Min(0) long expectedAutoRevision
    ) {
        return controlService.stop(
                roomId,
                memberId(user),
                expectedRevision,
                expectedAutoRevision
        );
    }

    // =========================================
    // 4. 현재 영상 건너뛰기
    // =========================================

    @PostMapping("/skip")
    public StudyRoomAutoPlaybackResponse skip(
            @PathVariable @Positive Long roomId,
            @AuthenticationPrincipal CustomOAuth2User user,

            @RequestHeader("X-Playback-Revision")
            @Min(0) long expectedRevision,

            @RequestHeader("X-Auto-Playback-Revision")
            @Min(0) long expectedAutoRevision
    ) {
        return controlService.skip(
                roomId,
                memberId(user),
                expectedRevision,
                expectedAutoRevision
        );
    }

    // =========================================
    // 5. 인증 회원 ID 추출
    // =========================================

    private UUID memberId(CustomOAuth2User user) {

        if (user == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "로그인이 필요합니다."
            );
        }

        return user.getMemberId();
    }
}
