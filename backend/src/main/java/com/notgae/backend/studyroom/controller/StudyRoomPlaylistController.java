package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.studyroom.dto.StudyRoomPlaylistDtos.*;
import com.notgae.backend.studyroom.service.StudyRoomPlaylistService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/study-rooms/{roomId}")
@Tag(
        name = "StudyRoomPlaylist",
        description = "스터디룸 공동 유튜브 재생목록"
)
public class StudyRoomPlaylistController {

    private final StudyRoomPlaylistService playlistService;

    @Operation(summary = "재생목록 조회")
    @GetMapping("/playlist")
    public ResponseEntity<PlaylistResponse> getPlaylist(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId
    ) {
        return ResponseEntity.ok(
                playlistService.getPlaylist(
                        roomId,
                        principal.getMemberId()
                )
        );
    }

    @Operation(summary = "재생목록에 영상 추가")
    @ApiResponse(responseCode = "201", description = "영상 등록 성공")
    @PostMapping("/playlist/items")
    public ResponseEntity<ItemResponse> add(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId,
            @Valid @RequestBody AddRequest request
    ) {
        ItemResponse response = playlistService.add(
                roomId,
                principal.getMemberId(),
                request
        );

        return ResponseEntity.created(
                URI.create(
                        "/api/study-rooms/" + roomId
                                + "/playlist/items/" + response.id()
                )
        ).body(response);
    }

    @Operation(summary = "재생목록 영상 삭제")
    @ApiResponse(responseCode = "204", description = "삭제 성공")
    @DeleteMapping("/playlist/items/{itemId}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId,
            @PathVariable Long itemId
    ) {
        playlistService.delete(
                roomId,
                itemId,
                principal.getMemberId()
        );

        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "재생목록 순서 변경")
    @PatchMapping("/playlist/items/order")
    public ResponseEntity<PlaylistResponse> reorder(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId,
            @Valid @RequestBody ReorderRequest request
    ) {
        return ResponseEntity.ok(
                playlistService.reorder(
                        roomId,
                        principal.getMemberId(),
                        request
                )
        );
    }

    @Operation(summary = "같이보기 활성화 설정 변경")
    @PatchMapping("/watch-settings")
    public ResponseEntity<WatchSettingsResponse> changeSettings(
            @AuthenticationPrincipal CustomOAuth2User principal,
            @PathVariable Long roomId,
            @Valid @RequestBody WatchSettingsRequest request
    ) {
        return ResponseEntity.ok(
                playlistService.changeWatchSettings(
                        roomId,
                        principal.getMemberId(),
                        request
                )
        );
    }
}