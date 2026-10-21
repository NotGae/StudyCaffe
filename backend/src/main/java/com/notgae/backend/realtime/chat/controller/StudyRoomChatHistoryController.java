package com.notgae.backend.realtime.chat.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.realtime.chat.dto.StudyRoomChatHistoryResponse;
import com.notgae.backend.realtime.chat.service.StudyRoomChatQueryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(
        name = "StudyRoomChat",
        description = "스터디룸 채팅 기록 조회 API"
)
@RestController
@RequestMapping("/api/study-rooms")
@RequiredArgsConstructor
public class StudyRoomChatHistoryController {

    private final StudyRoomChatQueryService chatQueryService;

    @Operation(summary = "스터디룸 채팅 기록 커서 조회")
    @GetMapping("/{roomId}/chat-messages")
    public ResponseEntity<StudyRoomChatHistoryResponse> getHistory(

            @AuthenticationPrincipal
            CustomOAuth2User principal,

            @PathVariable
            @Positive
            Long roomId,

            @RequestParam(required = false)
            @Positive
            Long cursor,

            @RequestParam(defaultValue = "30")
            @Min(1)
            @Max(50)
            int size
    ) {

        StudyRoomChatHistoryResponse response =
                chatQueryService.getHistory(
                        roomId,
                        principal.getMemberId(),
                        cursor,
                        size
                );

        return ResponseEntity.ok(response);
    }
}
