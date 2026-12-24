package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.studyroom.dto.*;
import com.notgae.backend.studyroom.service.StudyRoomMemberQueryService;
import com.notgae.backend.studyroom.service.StudyRoomService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@Tag(
        name = "StudyRoom",
        description = "상설 스터디룸 관리 API"
)
@RestController
@RequestMapping("/api/study-rooms")
@RequiredArgsConstructor
public class StudyRoomController {

    private final StudyRoomService studyRoomService;
    private final StudyRoomMemberQueryService memberQueryService;

    // ============================
    // 스터디룸 생성
    // ============================

    @Operation(summary = "스터디룸 생성")
    @PostMapping
    public ResponseEntity<StudyRoomResponse> create(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @Valid @RequestBody StudyRoomCreateRequest request
    ) {
        UUID memberId = principal.getMemberId();

        StudyRoomResponse response =
                studyRoomService.create(memberId, request);

        return ResponseEntity
                .created(URI.create(
                        "/api/study-rooms/" + response.id()
                ))
                .body(response);
    }

    // ============================
    // 스터디룸 목록
    // ============================

    @Operation(summary = "공개 스터디룸 목록 조회")
    @GetMapping
    public ResponseEntity<Page<StudyRoomResponse>> findAll(
            Pageable pageable
    ) {
        return ResponseEntity.ok(
                studyRoomService.findAll(pageable)
        );
    }

    // ============================
    // 스터디룸 상세
    // ============================

    @Operation(summary = "스터디룸 상세 조회")
    @GetMapping("/{roomId}")
    public ResponseEntity<StudyRoomResponse> findById(
            @PathVariable Long roomId
    ) {
        return ResponseEntity.ok(
                studyRoomService.findById(roomId)
        );
    }

    // ============================
    // 스터디룸 가입
    // ============================

    @Operation(summary = "스터디룸 가입")
    @PostMapping("/{roomId}/join")
    public ResponseEntity<StudyRoomResponse> join(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId,
            @Valid @RequestBody(required = false) StudyRoomJoinRequest request
    ) {
        UUID memberId = principal.getMemberId();

        String password =
                request == null
                        ? null
                        : request.password();

        StudyRoomResponse response =
                studyRoomService.join(
                        roomId,
                        memberId,
                        password
                );

        return ResponseEntity.ok(response);
    }

    // ============================
    // 스터디룸 탈퇴
    // ============================

    @Operation(summary = "스터디룸 탈퇴")
    @DeleteMapping("/{roomId}/members/me")
    public ResponseEntity<Void> leave(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        UUID memberId = principal.getMemberId();

        studyRoomService.leave(roomId, memberId);

        boolean isGuest = principal.getAuthorities().stream()
                .anyMatch(a -> "ROLE_GUEST".equals(a.getAuthority()));
        if (isGuest) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            SecurityContextHolder.clearContext();

            Cookie jsession = new Cookie("JSESSIONID", "");
            jsession.setPath("/");
            jsession.setHttpOnly(true);
            jsession.setMaxAge(0);
            response.addCookie(jsession);
        }

        return ResponseEntity.noContent().build();
    }

    // ============================
    // 스터디룸 수정
    // ============================

    @Operation(summary = "스터디룸 수정")
    @PatchMapping("/{roomId}")
    public ResponseEntity<StudyRoomResponse> update(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId,
            @Valid @RequestBody StudyRoomUpdateRequest request
    ) {
        UUID memberId = principal.getMemberId();

        return ResponseEntity.ok(
                studyRoomService.update(
                        roomId,
                        memberId,
                        request
                )
        );
    }

    // ============================
    // 스터디룸 폐쇄
    // ============================

    @Operation(summary = "스터디룸 폐쇄")
    @DeleteMapping("/{roomId}")
    public ResponseEntity<Void> close(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId
    ) {
        UUID memberId = principal.getMemberId();

        studyRoomService.close(roomId, memberId);

        return ResponseEntity.noContent().build();
    }

    // ==========================
    // 내가 소속된 스터디룸 조회
    // ==========================

    @Operation(summary = "내가 소속된 스터디룸 조회")
    @GetMapping("/members/me")
    public ResponseEntity<MyStudyRoomResponse> getMyRoom(
            @AuthenticationPrincipal CustomOAuth2User principal
    ) {
        UUID memberId = principal.getMemberId();

        return ResponseEntity.ok(
                studyRoomService.getMyRoom(memberId)
        );
    }

    @Operation(summary = "스터디룸 공개 범위 변경")
    @PatchMapping("/{roomId}/visibility")
    public ResponseEntity<StudyRoomResponse> changeVisibility(

            @AuthenticationPrincipal
            CustomOAuth2User authentication,

            @PathVariable
            Long roomId,

            @Valid @RequestBody
            StudyRoomVisibilityChangeRequest request
    ) {

        UUID memberId = authentication.getMemberId();

        StudyRoomResponse response =
                studyRoomService.changeVisibility(
                        roomId,
                        memberId,
                        request
                );

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "스터디룸 비밀번호 변경")
    @PatchMapping("/{roomId}/password")
    public ResponseEntity<Void> changePassword(

            @AuthenticationPrincipal
            CustomOAuth2User authentication,

            @PathVariable
            Long roomId,

            @Valid @RequestBody
            StudyRoomPasswordChangeRequest request
    ) {

        UUID memberId = authentication.getMemberId();

        studyRoomService.changePassword(
                roomId,
                memberId,
                request
        );

        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "스터디룸 참여자 목록 조회")
    @GetMapping("/{roomId}/members")
    public ResponseEntity<StudyRoomMembersResponse> getMembers(
            @AuthenticationPrincipal CustomOAuth2User authentication,
            @PathVariable Long roomId
    ) {
        return ResponseEntity.ok(
                memberQueryService.getMembers(roomId, authentication.getMemberId())
        );
    }
}