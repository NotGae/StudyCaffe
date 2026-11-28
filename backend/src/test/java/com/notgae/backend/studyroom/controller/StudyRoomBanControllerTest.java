package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.auth.oauth2.CustomOAuth2UserService;
import com.notgae.backend.config.SecurityConfig;
import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.global.exception.GlobalExceptionHandler;
import com.notgae.backend.studyroom.dto.StudyRoomBanListResponse;
import com.notgae.backend.studyroom.service.StudyRoomModerationService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StudyRoomModerationController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class
})
class StudyRoomBanControllerTest {

    private static final Long ROOM_ID = 3L;

    private static final UUID OWNER_ID =
            UUID.fromString(
                    "11111111-2222-3333-4444-555555555555"
            );

    private static final UUID TARGET_ID =
            UUID.fromString(
                    "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee"
            );

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    StudyRoomModerationService moderationService;

    @MockitoBean
    CustomOAuth2UserService customOAuth2UserService;

    @MockitoBean
    ClientRegistrationRepository clientRegistrationRepository;

    private UsernamePasswordAuthenticationToken signedIn() {

        CustomOAuth2User principal =
                mock(CustomOAuth2User.class);

        when(principal.getMemberId())
                .thenReturn(OWNER_ID);

        return new UsernamePasswordAuthenticationToken(
                principal,
                "N/A",
                List.of(
                        new SimpleGrantedAuthority("ROLE_USER")
                )
        );
    }

    // ==========================================
    // 1. 비로그인 차단
    // ==========================================

    @Test
    void ban_unauthenticated() throws Exception {

        mockMvc.perform(
                post("/api/study-rooms/3/bans/" + TARGET_ID).with(csrf())
        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(moderationService);
    }

    // ==========================================
    // 2. 밴 성공
    // ==========================================

    @Test
    void ban_success() throws Exception {

        mockMvc.perform(
                post("/api/study-rooms/3/bans/" + TARGET_ID).with(csrf())
                        .with(authentication(signedIn()))
        ).andExpect(status().isNoContent());

        verify(moderationService).ban(
                ROOM_ID,
                OWNER_ID,
                TARGET_ID
        );
    }

    // ==========================================
    // 3. 밴 해제 성공
    // ==========================================

    @Test
    void unban_success() throws Exception {

        mockMvc.perform(
                delete("/api/study-rooms/3/bans/" + TARGET_ID).with(csrf())
                        .with(authentication(signedIn()))
        ).andExpect(status().isNoContent());

        verify(moderationService).unban(
                ROOM_ID,
                OWNER_ID,
                TARGET_ID
        );
    }

    // ==========================================
    // 4. 밴 목록 조회
    // ==========================================

    @Test
    void getBans_success() throws Exception {

        when(moderationService.getBans(
                ROOM_ID,
                OWNER_ID
        )).thenReturn(
                new StudyRoomBanListResponse(
                        ROOM_ID,
                        List.of()
                )
        );

        mockMvc.perform(
                        get("/api/study-rooms/3/bans")
                                .with(authentication(signedIn()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomId").value(3))
                .andExpect(jsonPath("$.members").isArray())
                .andExpect(jsonPath("$.members").isEmpty());

        verify(moderationService).getBans(
                ROOM_ID,
                OWNER_ID
        );
    }

    // ==========================================
    // 5. 방장 아닌 사용자
    // ==========================================

    @Test
    void ban_nonOwner() throws Exception {

        doThrow(
                new BusinessException(
                        ErrorCode.ROOM_OWNER_ONLY
                )
        ).when(moderationService).ban(
                ROOM_ID,
                OWNER_ID,
                TARGET_ID
        );

        mockMvc.perform(
                        post("/api/study-rooms/3/bans/" + TARGET_ID).with(csrf())
                                .with(authentication(signedIn()))
                )
                .andExpect(status().isForbidden())
                .andExpect(
                        jsonPath("$.title")
                                .value("ROOM_OWNER_ONLY")
                );
    }

    // ==========================================
    // 6. 중복 밴
    // ==========================================

    @Test
    void ban_alreadyBanned() throws Exception {

        doThrow(
                new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "이미 차단된 회원입니다."
                )
        ).when(moderationService).ban(
                ROOM_ID,
                OWNER_ID,
                TARGET_ID
        );

        mockMvc.perform(
                post("/api/study-rooms/3/bans/" + TARGET_ID).with(csrf())
                        .with(authentication(signedIn()))
        ).andExpect(status().isConflict());
    }

    // ==========================================
    // 7. 없는 밴 해제
    // ==========================================

    @Test
    void unban_notBanned() throws Exception {

        doThrow(
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "차단 기록이 존재하지 않습니다."
                )
        ).when(moderationService).unban(
                ROOM_ID,
                OWNER_ID,
                TARGET_ID
        );

        mockMvc.perform(
                delete("/api/study-rooms/3/bans/" + TARGET_ID).with(csrf())
                        .with(authentication(signedIn()))
        ).andExpect(status().isNotFound());
    }
}