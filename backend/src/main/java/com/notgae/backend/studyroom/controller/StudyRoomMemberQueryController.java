package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.studyroom.dto.StudyRoomMembersResponse;
import com.notgae.backend.studyroom.service.StudyRoomMemberQueryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(
        name = "StudyRoomMember",
        description = "스터디룸 참여자 조회 API"
)
@RestController
@RequestMapping("/api/study-rooms")
@RequiredArgsConstructor
public class StudyRoomMemberQueryController {

    private final StudyRoomMemberQueryService
            memberQueryService;

    @Operation(summary = "스터디룸 참여자 목록 조회")
    @GetMapping("/{roomId}/members")
    public ResponseEntity<StudyRoomMembersResponse> getMembers(
            @AuthenticationPrincipal CustomOAuth2User authentication,
            @PathVariable Long roomId
    ) {

        UUID memberId = authentication.getMemberId();

        StudyRoomMembersResponse response =
                memberQueryService.getMembers(
                        roomId,
                        memberId
                );

        return ResponseEntity.ok(response);
    }
}