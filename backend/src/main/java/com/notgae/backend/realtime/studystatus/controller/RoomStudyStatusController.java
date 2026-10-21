package com.notgae.backend.realtime.studystatus.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.realtime.studystatus.dto.RoomStudyStatusSnapshot;
import com.notgae.backend.realtime.studystatus.service.RoomStudyStatusQueryService;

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
        name = "RoomStudyStatus",
        description = "스터디룸 회원별 공부 상태 조회"
)
@RestController
@RequestMapping("/api/study-rooms")
@RequiredArgsConstructor
public class RoomStudyStatusController {

    private final RoomStudyStatusQueryService queryService;

    @Operation(summary = "스터디룸 공부 상태 전체 조회")
    @GetMapping("/{roomId}/study-status")
    public ResponseEntity<RoomStudyStatusSnapshot> getSnapshot(

            @AuthenticationPrincipal CustomOAuth2User principal,

            @PathVariable Long roomId
    ) {
        return ResponseEntity.ok(
                queryService.getSnapshot(
                        roomId,
                        principal.getMemberId()
                )
        );
    }
}