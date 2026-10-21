
package com.notgae.backend.studysession.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.auth.oauth2.CustomOAuth2UserService;
import com.notgae.backend.config.SecurityConfig;
import com.notgae.backend.studysession.dto.DailyStudyTimeResponse;
import com.notgae.backend.studysession.dto.StudySessionStatisticsResponse;
import com.notgae.backend.studysession.service.StudySessionStatisticsService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StudySessionStatisticsController.class)
@Import(SecurityConfig.class)
class StudySessionStatisticsControllerTest {

    private static final UUID MEMBER_ID =
            UUID.fromString("11111111-2222-3333-4444-555555555555");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    StudySessionStatisticsService statisticsService;

    @MockitoBean
    CustomOAuth2UserService customOAuth2UserService;

    @MockitoBean
    ClientRegistrationRepository clientRegistrationRepository;

    private UsernamePasswordAuthenticationToken signedIn() {
        CustomOAuth2User principal = mock(CustomOAuth2User.class);

        when(principal.getMemberId()).thenReturn(MEMBER_ID);

        return new UsernamePasswordAuthenticationToken(
                principal,
                "N/A",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    private StudySessionStatisticsResponse response(
            LocalDate start,
            LocalDate end,
            LocalDate studiedOn,
            long seconds
    ) {
        List<DailyStudyTimeResponse> days =
                start.datesUntil(end.plusDays(1))
                        .map(date -> new DailyStudyTimeResponse(
                                date,
                                date.equals(studiedOn) ? seconds : 0L
                        ))
                        .toList();

        return new StudySessionStatisticsResponse(
                start,
                end,
                seconds,
                days
        );
    }

    @Test
    @DisplayName("비로그인 사용자의 통계 조회는 401을 반환한다")
    void statistics_unauthenticated() throws Exception {

        for (String path : List.of("today", "week", "month")) {
            mockMvc.perform(
                    get("/api/study-sessions/statistics/{path}", path)
            ).andExpect(status().isUnauthorized());
        }

        verifyNoInteractions(statisticsService);
    }

    @Test
    @DisplayName("인증된 사용자는 오늘 공부 통계를 조회할 수 있다")
    void today_authenticated() throws Exception {
        // given
        LocalDate today = LocalDate.of(2026, 10, 16);

        StudySessionStatisticsResponse result =
                response(today, today, today, 3600L);

        when(statisticsService.getToday(MEMBER_ID))
                .thenReturn(result);

        // when & then
        mockMvc.perform(
                        get("/api/study-sessions/statistics/today")
                                .with(authentication(signedIn()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate")
                        .value("2026-10-16"))
                .andExpect(jsonPath("$.endDate")
                        .value("2026-10-16"))
                .andExpect(jsonPath("$.totalStudySeconds")
                        .value(3600))
                .andExpect(jsonPath("$.dailyStudyTimes[0].date")
                        .value("2026-10-16"))
                .andExpect(jsonPath("$.dailyStudyTimes[0].studySeconds")
                        .value(3600));

        verify(statisticsService).getToday(MEMBER_ID);
    }

    @Test
    @DisplayName("인증된 사용자는 월요일부터 일요일까지의 주간 통계를 조회한다")
    void week_authenticated() throws Exception {
        // given
        LocalDate start = LocalDate.of(2026, 10, 12);
        LocalDate end = LocalDate.of(2026, 10, 18);
        LocalDate today = LocalDate.of(2026, 10, 16);

        StudySessionStatisticsResponse result =
                response(start, end, today, 7200L);

        when(statisticsService.getThisWeek(MEMBER_ID))
                .thenReturn(result);

        // when & then
        mockMvc.perform(
                        get("/api/study-sessions/statistics/week")
                                .with(authentication(signedIn()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate")
                        .value("2026-10-12"))
                .andExpect(jsonPath("$.endDate")
                        .value("2026-10-18"))
                .andExpect(jsonPath("$.totalStudySeconds")
                        .value(7200))
                .andExpect(jsonPath("$.dailyStudyTimes.length()")
                        .value(7))
                .andExpect(jsonPath("$.dailyStudyTimes[4].studySeconds")
                        .value(7200));

        verify(statisticsService).getThisWeek(MEMBER_ID);
    }

    @Test
    @DisplayName("인증된 사용자는 이번 달의 공부 통계를 조회한다")
    void month_authenticated() throws Exception {
        // given
        LocalDate start = LocalDate.of(2026, 10, 1);
        LocalDate end = LocalDate.of(2026, 10, 31);
        LocalDate today = LocalDate.of(2026, 10, 16);

        StudySessionStatisticsResponse result =
                response(start, end, today, 10800L);

        when(statisticsService.getThisMonth(MEMBER_ID))
                .thenReturn(result);

        // when & then
        mockMvc.perform(
                        get("/api/study-sessions/statistics/month")
                                .with(authentication(signedIn()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate")
                        .value("2026-10-01"))
                .andExpect(jsonPath("$.endDate")
                        .value("2026-10-31"))
                .andExpect(jsonPath("$.totalStudySeconds")
                        .value(10800))
                .andExpect(jsonPath("$.dailyStudyTimes.length()")
                        .value(31))
                .andExpect(jsonPath("$.dailyStudyTimes[15].studySeconds")
                        .value(10800));

        verify(statisticsService).getThisMonth(MEMBER_ID);
    }
}
