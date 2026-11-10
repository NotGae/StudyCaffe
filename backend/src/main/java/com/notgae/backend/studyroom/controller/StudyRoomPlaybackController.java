package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.studyroom.domain.StudyRoomPlaybackSnapshot;
import com.notgae.backend.studyroom.dto.StudyRoomPlaybackRequests.PlayRequest;
import com.notgae.backend.studyroom.dto.StudyRoomPlaybackRequests.SeekRequest;
import com.notgae.backend.studyroom.service.StudyRoomPlaybackService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/study-rooms/{roomId}/playback")
@Tag(
        name = "StudyRoomPlayback",
        description = "스터디룸 같이보기 재생 제어 API"
)
public class StudyRoomPlaybackController {

    private static final String REVISION_HEADER =
            "X-Playback-Revision";

    private final StudyRoomPlaybackService playbackService;

    // ==========================================
    // 1. 현재 재생 상태 조회
    // ==========================================

    @Operation(summary = "현재 재생 상태 조회")
    @GetMapping
    public ResponseEntity<StudyRoomPlaybackSnapshot> getPlayback(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        playbackService.getPlayback(
                                roomId,
                                principal.getMemberId()
                        )
                );
    }

    // ==========================================
    // 2. 영상 선택 및 재생
    // ==========================================

    @Operation(summary = "영상 선택 및 재생")
    @PostMapping("/play")
    public ResponseEntity<StudyRoomPlaybackSnapshot> play(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId,
            @RequestHeader(REVISION_HEADER)
            @Parameter(description = "현재 재생 상태 revision")
            long expectedRevision,
            @Valid @RequestBody PlayRequest request
    ) {
        return ResponseEntity.ok(
                playbackService.play(
                        roomId,
                        principal.getMemberId(),
                        request,
                        expectedRevision
                )
        );
    }

    // ==========================================
    // 3. 일시정지
    // ==========================================

    @Operation(summary = "영상 일시정지")
    @PostMapping("/pause")
    public ResponseEntity<StudyRoomPlaybackSnapshot> pause(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId,
            @RequestHeader(REVISION_HEADER)
            long expectedRevision
    ) {
        return ResponseEntity.ok(
                playbackService.pause(
                        roomId,
                        principal.getMemberId(),
                        expectedRevision
                )
        );
    }

    // ==========================================
    // 4. 재개
    // ==========================================

    @Operation(summary = "영상 재개")
    @PostMapping("/resume")
    public ResponseEntity<StudyRoomPlaybackSnapshot> resume(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId,
            @RequestHeader(REVISION_HEADER)
            long expectedRevision
    ) {
        return ResponseEntity.ok(
                playbackService.resume(
                        roomId,
                        principal.getMemberId(),
                        expectedRevision
                )
        );
    }

    // ==========================================
    // 5. 탐색
    // ==========================================

    @Operation(summary = "재생 위치 변경")
    @PostMapping("/seek")
    public ResponseEntity<StudyRoomPlaybackSnapshot> seek(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId,
            @RequestHeader(REVISION_HEADER)
            long expectedRevision,
            @Valid @RequestBody SeekRequest request
    ) {
        return ResponseEntity.ok(
                playbackService.seek(
                        roomId,
                        principal.getMemberId(),
                        request,
                        expectedRevision
                )
        );
    }

    // ==========================================
    // 6. 정지
    // ==========================================

    @Operation(summary = "영상 정지")
    @PostMapping("/stop")
    public ResponseEntity<StudyRoomPlaybackSnapshot> stop(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId,
            @RequestHeader(REVISION_HEADER)
            long expectedRevision
    ) {
        return ResponseEntity.ok(
                playbackService.stop(
                        roomId,
                        principal.getMemberId(),
                        expectedRevision
                )
        );
    }
}
