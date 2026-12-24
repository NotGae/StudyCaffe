package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.auth.oauth2.CustomOAuth2UserService;
import com.notgae.backend.config.SecurityConfig;
import com.notgae.backend.global.exception.GlobalExceptionHandler;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.MemberRole;
import com.notgae.backend.studyroom.domain.StudyRoomStatus;
import com.notgae.backend.studyroom.domain.StudyRoomVisibility;
import com.notgae.backend.studyroom.dto.StudyRoomResponse;
import com.notgae.backend.studyroom.service.StudyRoomGuestService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudyRoomGuestController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class StudyRoomGuestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudyRoomGuestService guestService;

    @MockitoBean
    private CustomOAuth2UserService customOAuth2UserService;

    @Test
    void anonymousUserCanJoinAllowedRoomAsGuestWithCsrf() throws Exception {
        UUID guestId = UUID.randomUUID();
        Member guest = Member.createGuest("게스트1");
        ReflectionTestUtils.setField(guest, "id", guestId);
        StudyRoomResponse response = new StudyRoomResponse(
                7L,
                UUID.randomUUID(),
                "게스트 방",
                "설명",
                10,
                2,
                StudyRoomStatus.ACTIVE,
                Instant.now(),
                StudyRoomVisibility.PUBLIC,
                false,
                null,
                null,
                true
        );

        when(guestService.joinAsGuest(eq(7L), eq("게스트1"), eq(null), any()))
                .thenReturn(new StudyRoomGuestService.GuestJoinResult(response, guest));

        mockMvc.perform(post("/api/study-rooms/7/guest-join")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nickname\":\"게스트1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.allowGuests").value(true));
    }

    @Test
    void guestRoleIsForbiddenFromStudySessionsAndRoomCreation() throws Exception {
        CustomOAuth2User guestPrincipal = new CustomOAuth2User(
                UUID.randomUUID(),
                Map.of("guest", true, "name", "게스트1"),
                List.of(new SimpleGrantedAuthority(MemberRole.ROLE_GUEST.name()))
        );
        var guestAuth = UsernamePasswordAuthenticationToken.authenticated(
                guestPrincipal,
                null,
                guestPrincipal.getAuthorities()
        );

        mockMvc.perform(get("/api/study-sessions/active").with(authentication(guestAuth)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/study-rooms")
                        .with(authentication(guestAuth))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"방\"}"))
                .andExpect(status().isForbidden());
    }
}
