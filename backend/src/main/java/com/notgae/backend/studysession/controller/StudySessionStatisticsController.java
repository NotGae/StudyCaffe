
package com.notgae.backend.studysession.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.studysession.dto.StudySessionStatisticsResponse;
import com.notgae.backend.studysession.service.StudySessionStatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(
        name = "StudySession Statistics",
        description = "공부 시간 통계 조회 API"
)
@RestController
@RequestMapping("/api/study-sessions/statistics")
@RequiredArgsConstructor
public class StudySessionStatisticsController {

    private final StudySessionStatisticsService statisticsService;

    @Operation(
            summary = "오늘 공부 시간 조회",
            description = "한국 시간 기준 오늘의 공부 시간을 조회합니다."
    )
    @GetMapping("/today")
    public ResponseEntity<StudySessionStatisticsResponse> getToday(
            @AuthenticationPrincipal CustomOAuth2User principal
    ) {
        return ResponseEntity.ok(
                statisticsService.getToday(principal.getMemberId())
        );
    }

    @Operation(
            summary = "이번 주 공부 시간 조회",
            description = "한국 시간 기준 월요일부터 일요일까지의 공부 시간을 조회합니다."
    )
    @GetMapping("/week")
    public ResponseEntity<StudySessionStatisticsResponse> getThisWeek(
            @AuthenticationPrincipal CustomOAuth2User principal
    ) {
        return ResponseEntity.ok(
                statisticsService.getThisWeek(principal.getMemberId())
        );
    }

    @Operation(
            summary = "이번 달 공부 시간 조회",
            description = "한국 시간 기준 매월 1일부터 마지막 날까지의 공부 시간을 조회합니다."
    )
    @GetMapping("/month")
    public ResponseEntity<StudySessionStatisticsResponse> getThisMonth(
            @AuthenticationPrincipal CustomOAuth2User principal
    ) {
        return ResponseEntity.ok(
                statisticsService.getThisMonth(principal.getMemberId())
        );
    }
}
