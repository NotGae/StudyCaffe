package com.notgae.backend.studysession.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.auth.oauth2.CustomOAuth2UserService;
import com.notgae.backend.config.SecurityConfig;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.dto.StudySessionResponse;
import com.notgae.backend.studysession.service.StudySessionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudySessionController.class)
@Import(SecurityConfig.class)
class StudySessionControllerTest {

    private static final UUID MEMBER_ID =
            UUID.fromString("11111111-2222-3333-4444-555555555555");
    private static final long ROOM_ID = 7L;
    private static final long SESSION_ID = 15L;
    private static final Instant START = Instant.parse("2026-10-15T01:00:00Z");

    @Autowired MockMvc mockMvc;

    @MockitoBean StudySessionService studySessionService;
    @MockitoBean CustomOAuth2UserService customOAuth2UserService;
    @MockitoBean ClientRegistrationRepository clientRegistrationRepository;

    private UsernamePasswordAuthenticationToken signedIn() {
        CustomOAuth2User principal = mock(CustomOAuth2User.class);
        when(principal.getMemberId()).thenReturn(MEMBER_ID);
        return new UsernamePasswordAuthenticationToken(
                principal, "N/A", List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    private StudySessionResponse response(StudySessionStatus status) {
        return new StudySessionResponse(
                SESSION_ID, ROOM_ID, MEMBER_ID, status,
                START,
                status == StudySessionStatus.STUDYING ? START : null,
                status == StudySessionStatus.COMPLETED ? START.plusSeconds(1800) : null,
                status == StudySessionStatus.STUDYING ? 0L : 1800L,
                1800L
        );
    }

    @Test
    @DisplayName("비로그인 사용자의 공부 시작 요청은 401")
    void start_unauthenticated() throws Exception {
        mockMvc.perform(post("/api/study-sessions").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomId\":7}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(studySessionService);
    }

    @Test
    @DisplayName("비로그인 사용자의 활성 세션 조회는 401")
    void active_unauthenticated() throws Exception {
        mockMvc.perform(get("/api/study-sessions/me/active"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(studySessionService);
    }

    @Test
    @DisplayName("비로그인 사용자의 일시정지·재개·종료 요청은 401")
    void transitions_unauthenticated() throws Exception {
        for (String action : List.of("pause", "resume", "finish")) {
            mockMvc.perform(post("/api/study-sessions/{id}/{action}", SESSION_ID, action).with(csrf()))
                    .andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(studySessionService);
    }

    @Test
    @DisplayName("인증된 사용자가 공부 시작 시 201 및 Location 반환")
    void start_authenticated() throws Exception {
        when(studySessionService.start(ROOM_ID, MEMBER_ID))
                .thenReturn(response(StudySessionStatus.STUDYING));

        mockMvc.perform(post("/api/study-sessions").with(csrf())
                        .with(authentication(signedIn()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomId\":7}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/study-sessions/15"))
                .andExpect(jsonPath("$.id").value(15))
                .andExpect(jsonPath("$.status").value("STUDYING"))
                .andExpect(jsonPath("$.roomId").value(7));

        verify(studySessionService).start(ROOM_ID, MEMBER_ID);
    }

    @Test
    @DisplayName("roomId 누락/음수/0은 400")
    void start_invalidRoomId() throws Exception {
        for (String body : List.of("{}", "{\"roomId\":0}", "{\"roomId\":-1}")) {
            mockMvc.perform(post("/api/study-sessions").with(csrf())
                            .with(authentication(signedIn()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(studySessionService);
    }

    @Test
    @DisplayName("인증된 사용자가 일시정지 가능")
    void pause_authenticated() throws Exception {
        when(studySessionService.pause(SESSION_ID, MEMBER_ID))
                .thenReturn(response(StudySessionStatus.PAUSED));

        mockMvc.perform(post("/api/study-sessions/{id}/pause", SESSION_ID).with(csrf())
                        .with(authentication(signedIn())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAUSED"))
                .andExpect(jsonPath("$.accumulatedSeconds").value(1800));
        verify(studySessionService).pause(SESSION_ID, MEMBER_ID);
    }

    @Test
    @DisplayName("인증된 사용자가 재개 가능")
    void resume_authenticated() throws Exception {
        when(studySessionService.resume(SESSION_ID, MEMBER_ID))
                .thenReturn(response(StudySessionStatus.STUDYING));

        mockMvc.perform(post("/api/study-sessions/{id}/resume", SESSION_ID).with(csrf())
                        .with(authentication(signedIn())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("STUDYING"));
        verify(studySessionService).resume(SESSION_ID, MEMBER_ID);
    }

    @Test
    @DisplayName("인증된 사용자가 종료 가능")
    void finish_authenticated() throws Exception {
        when(studySessionService.finish(SESSION_ID, MEMBER_ID))
                .thenReturn(response(StudySessionStatus.COMPLETED));

        mockMvc.perform(post("/api/study-sessions/{id}/finish", SESSION_ID).with(csrf())
                        .with(authentication(signedIn())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.endedAt").exists());
        verify(studySessionService).finish(SESSION_ID, MEMBER_ID);
    }

    @Test
    @DisplayName("인증된 사용자가 내 활성 세션 조회 가능")
    void active_authenticated() throws Exception {
        when(studySessionService.getActive(MEMBER_ID))
                .thenReturn(response(StudySessionStatus.STUDYING));

        mockMvc.perform(get("/api/study-sessions/me/active")
                        .with(authentication(signedIn())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value(MEMBER_ID.toString()))
                .andExpect(jsonPath("$.currentStudySeconds").value(1800));
        verify(studySessionService).getActive(MEMBER_ID);
    }
}
