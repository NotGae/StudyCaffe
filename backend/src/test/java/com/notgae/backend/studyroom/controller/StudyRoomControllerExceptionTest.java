package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.auth.oauth2.CustomOAuth2UserService;
import com.notgae.backend.config.SecurityConfig;
import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.global.exception.GlobalExceptionHandler;
import com.notgae.backend.studyroom.service.StudyRoomMemberQueryService;
import com.notgae.backend.studyroom.service.StudyRoomService;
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

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudyRoomController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class StudyRoomControllerExceptionTest {

    private static final UUID MEMBER_ID =
            UUID.fromString("11111111-2222-3333-4444-555555555555");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    StudyRoomService studyRoomService;

    @MockitoBean
    StudyRoomMemberQueryService memberQueryService;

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

    @Test
    @DisplayName("존재하지 않는 스터디룸 조회 시 404와 ROOM_NOT_FOUND")
    void findById_notFound() throws Exception {
        when(studyRoomService.findById(999L))
                .thenThrow(new BusinessException(ErrorCode.ROOM_NOT_FOUND));

        mockMvc.perform(get("/api/study-rooms/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("ROOM_NOT_FOUND"))
                .andExpect(jsonPath("$.detail").value("스터디룸을 찾을 수 없습니다."));
    }

    @Test
    @DisplayName("방장이 아닌 회원의 폐쇄 시도는 403과 ROOM_OWNER_ONLY")
    void close_notOwner() throws Exception {
        doThrow(new BusinessException(ErrorCode.ROOM_OWNER_ONLY))
                .when(studyRoomService).close(eq(1L), eq(MEMBER_ID));

        mockMvc.perform(delete("/api/study-rooms/1").with(csrf())
                        .with(authentication(signedIn())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.title").value("ROOM_OWNER_ONLY"));
    }

    @Test
    @DisplayName("다른 가입자가 남아 있으면 409와 ROOM_HAS_MEMBERS")
    void close_hasMembers() throws Exception {
        doThrow(new BusinessException(ErrorCode.ROOM_HAS_MEMBERS))
                .when(studyRoomService).close(eq(1L), eq(MEMBER_ID));

        mockMvc.perform(delete("/api/study-rooms/1").with(csrf())
                        .with(authentication(signedIn())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("ROOM_HAS_MEMBERS"));
    }
}
