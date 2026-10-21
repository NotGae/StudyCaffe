package com.notgae.backend.realtime.presence.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.realtime.presence.dto.StudyRoomPresenceResponse;
import com.notgae.backend.realtime.presence.service.StudyRoomPresenceRegistry;
import com.notgae.backend.realtime.security.StudyRoomAuthorizationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(
        name = "StudyRoomPresence",
        description = "스터디룸 실시간 접속자 관리"
)
@RestController
@RequestMapping("/api/study-rooms")
@RequiredArgsConstructor
public class StudyRoomPresenceController {

    private final StudyRoomPresenceRegistry presenceRegistry;
    private final StudyRoomAuthorizationService authorizationService;

    @Operation(summary = "스터디룸 현재 접속자 조회")
    @GetMapping("/{roomId}/presence")
    public ResponseEntity<StudyRoomPresenceResponse> getPresence(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId
    ) {

        authorizationService.verifyMembership(
                principal.getMemberId(),
                roomId
        );

        return ResponseEntity.ok(
                presenceRegistry.snapshot(roomId)
        );
    }
}