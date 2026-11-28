package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2UserService;
import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.config.SecurityConfig;
import com.notgae.backend.studyroom.dto.MyStudyRoomResponse;
import com.notgae.backend.studyroom.service.StudyRoomMemberQueryService;
import com.notgae.backend.studyroom.service.StudyRoomService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Controller authentication/authorization tests using the real SecurityFilterChain. */
@WebMvcTest(StudyRoomController.class)
@Import(SecurityConfig.class)
class StudyRoomControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    StudyRoomService studyRoomService;

    @MockitoBean
    StudyRoomMemberQueryService memberQueryService;

    @MockitoBean
    CustomOAuth2UserService customOAuth2UserService;

    // Required by oauth2Login() in the imported security configuration.
    @MockitoBean
    ClientRegistrationRepository clientRegistrationRepository;

    private static final UUID MEMBER_ID =
            UUID.fromString(
                    "11111111-2222-3333-4444-555555555555"
            );

    private RequestPostProcessor signedIn() {

        CustomOAuth2User principal = new CustomOAuth2User(
                MEMBER_ID,
                Map.of("sub", "test-user"),
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        var auth = new UsernamePasswordAuthenticationToken(
                principal,
                "N/A",
                principal.getAuthorities()
        );

        return authentication(auth);
    }

    @Test
    @DisplayName("비로그인 사용자도 스터디룸 목록을 조회할 수 있다")
    void findAll_public() throws Exception {
        when(studyRoomService.findAll(any())).thenReturn(Page.empty());

        mockMvc.perform(get("/api/study-rooms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("비로그인 사용자는 스터디룸을 생성할 수 없다")
    void create_unauthenticated() throws Exception {
        mockMvc.perform(post("/api/study-rooms").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"알고리즘 스터디\",\"capacity\":5}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(studyRoomService);
    }

    @Test
    @DisplayName("비로그인 사용자는 스터디룸에 가입할 수 없다")
    void join_unauthenticated() throws Exception {
        mockMvc.perform(post("/api/study-rooms/1/join").with(csrf()))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(studyRoomService);
    }

    @Test
    @DisplayName("비로그인 사용자는 스터디룸을 수정할 수 없다")
    void update_unauthenticated() throws Exception {
        mockMvc.perform(patch("/api/study-rooms/1").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"수정된 스터디\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(studyRoomService);
    }

    @Test
    @DisplayName("비로그인 사용자는 스터디룸에서 탈퇴할 수 없다")
    void leave_unauthenticated() throws Exception {
        mockMvc.perform(delete("/api/study-rooms/1/members/me").with(csrf()))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(studyRoomService);
    }

    @Test
    @DisplayName("비로그인 사용자는 스터디룸을 폐쇄할 수 없다")
    void close_unauthenticated() throws Exception {
        mockMvc.perform(delete("/api/study-rooms/1").with(csrf()))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(studyRoomService);
    }


    @Test
    @DisplayName("로그인한 사용자는 스터디룸을 폐쇄할 수 있다")
    void close_authenticated() throws Exception {

        mockMvc.perform(
                        delete("/api/study-rooms/1").with(csrf())
                                .with(signedIn())
                )
                .andExpect(status().isNoContent());

        verify(studyRoomService).close(1L, MEMBER_ID);
    }



    @Test
    @DisplayName("로그인한 사용자는 스터디룸에서 탈퇴할 수 있다")
    void leave_authenticated() throws Exception {

        mockMvc.perform(
                        delete("/api/study-rooms/1/members/me").with(csrf())
                                .with(signedIn())
                )
                .andExpect(status().isNoContent());

        verify(studyRoomService).leave(1L, MEMBER_ID);
    }

    @Test
    @DisplayName("로그인 회원의 소속 스터디룸을 조회한다")
    void getMyRoom_joined() throws Exception {

        when(studyRoomService.getMyRoom(MEMBER_ID))
                .thenReturn(new MyStudyRoomResponse(3L));

        mockMvc.perform(
                        get("/api/study-rooms/members/me")
                                .with(signedIn())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomId").value(3));

        verify(studyRoomService).getMyRoom(MEMBER_ID);
    }

    @Test
    @DisplayName("소속 방이 없으면 roomId null을 반환한다")
    void getMyRoom_notJoined() throws Exception {

        when(studyRoomService.getMyRoom(MEMBER_ID))
                .thenReturn(new MyStudyRoomResponse(null));

        mockMvc.perform(
                        get("/api/study-rooms/members/me")
                                .with(signedIn())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomId").value(nullValue()));
    }

    @Test
    @DisplayName("비로그인 사용자는 내 스터디룸을 조회할 수 없다")
    void getMyRoom_unauthenticated() throws Exception {

        mockMvc.perform(
                        get("/api/study-rooms/members/me")
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(studyRoomService);
    }

    @Test
    @DisplayName("비로그인 사용자는 WebSocket 연결이 거부된다")
    void websocket_unauthenticated() throws Exception {
        mockMvc.perform(get("/ws"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("비공개방 가입 비밀번호를 Service에 전달한다")
    void join_privateRoom_passesPassword() throws Exception {

        UUID memberId = UUID.randomUUID();

        mockMvc.perform(
                        post("/api/study-rooms/3/join").with(csrf())
                                .with(authentication(signedIn(memberId)))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                        {"password":"MyRoom2026!"}
                        """)
                )
                .andExpect(status().isOk());

        verify(studyRoomService).join(
                3L,
                memberId,
                "MyRoom2026!"
        );
    }

    @Test
    @DisplayName("공개방은 요청 본문 없이 가입할 수 있다")
    void join_publicRoom_withoutBody() throws Exception {

        UUID memberId = UUID.randomUUID();

        mockMvc.perform(
                        post("/api/study-rooms/3/join").with(csrf())
                                .with(authentication(signedIn(memberId)))
                )
                .andExpect(status().isOk());

        verify(studyRoomService).join(
                3L,
                memberId,
                null
        );
    }


    private UsernamePasswordAuthenticationToken signedIn(UUID memberId) {

        CustomOAuth2User principal = new CustomOAuth2User(
                memberId,
                Map.of("sub", "test-user"),
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        return new UsernamePasswordAuthenticationToken(
                principal,
                "N/A",
                principal.getAuthorities()
        );
    }
}
