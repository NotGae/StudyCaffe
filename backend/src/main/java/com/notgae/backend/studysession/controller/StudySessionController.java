package com.notgae.backend.studysession.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.studysession.dto.StudySessionResponse;
import com.notgae.backend.studysession.dto.StudySessionStartRequest;
import com.notgae.backend.studysession.service.StudySessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@Tag(name = "StudySession", description = "공부 세션 관리 API")
@RestController
@RequestMapping("/api/study-sessions")
@RequiredArgsConstructor
public class StudySessionController {

    private final StudySessionService studySessionService;

    @Operation(summary = "공부 시작")
    @PostMapping
    public ResponseEntity<StudySessionResponse> start(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @Valid @RequestBody StudySessionStartRequest request
    ) {
        UUID memberId = principal.getMemberId();
        StudySessionResponse response = request.subject() == null
                ? studySessionService.start(request.roomId(), memberId)
                : studySessionService.start(request.roomId(), memberId, request.subject());
        return ResponseEntity.created(URI.create("/api/study-sessions/" + response.id()))
                .body(response);
    }

    @Operation(summary = "공부 일시정지")
    @PostMapping("/{sessionId}/pause")
    public ResponseEntity<StudySessionResponse> pause(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long sessionId
    ) {
        return ResponseEntity.ok(studySessionService.pause(sessionId, principal.getMemberId()));
    }

    @Operation(summary = "공부 재개")
    @PostMapping("/{sessionId}/resume")
    public ResponseEntity<StudySessionResponse> resume(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long sessionId
    ) {
        return ResponseEntity.ok(studySessionService.resume(sessionId, principal.getMemberId()));
    }

    @Operation(summary = "공부 종료")
    @PostMapping("/{sessionId}/finish")
    public ResponseEntity<StudySessionResponse> finish(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long sessionId
    ) {
        return ResponseEntity.ok(studySessionService.finish(sessionId, principal.getMemberId()));
    }

    @Operation(summary = "내 완료된 공부 세션 기록 조회")
    @GetMapping("/me")
    public ResponseEntity<Page<StudySessionResponse>> getCompleted(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PageableDefault(size = 20, sort = "startedAt", direction = Sort.Direction.DESC)
            Pageable pageable
    ) {
        return ResponseEntity.ok(studySessionService.getCompleted(principal.getMemberId(), pageable));
    }

    @Operation(summary = "내 활성 공부 세션 조회")
    @GetMapping("/me/active")
    public ResponseEntity<StudySessionResponse> getActive(
            @AuthenticationPrincipal CustomOAuth2User principal
    ) {
        return ResponseEntity.ok(studySessionService.getActive(principal.getMemberId()));
    }
}
