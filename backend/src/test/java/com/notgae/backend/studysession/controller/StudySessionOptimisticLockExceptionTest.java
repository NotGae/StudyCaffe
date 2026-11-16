package com.notgae.backend.studysession.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.auth.oauth2.CustomOAuth2UserService;
import com.notgae.backend.config.SecurityConfig;
import com.notgae.backend.global.exception.GlobalExceptionHandler;
import com.notgae.backend.studysession.service.StudySessionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudySessionController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class StudySessionOptimisticLockExceptionTest {

    private static final UUID MEMBER_ID = UUID.fromString("11111111-2222-3333-4444-555555555555");

    @Autowired MockMvc mockMvc;
    @MockitoBean StudySessionService studySessionService;
    @MockitoBean CustomOAuth2UserService customOAuth2UserService;
    @MockitoBean ClientRegistrationRepository clientRegistrationRepository;

    private UsernamePasswordAuthenticationToken signedIn() {
        CustomOAuth2User principal = mock(CustomOAuth2User.class);
        when(principal.getMemberId()).thenReturn(MEMBER_ID);
        return new UsernamePasswordAuthenticationToken(
                principal, "N/A", List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }

    @Test
    void pause_optimisticLockConflict_returns409() throws Exception {
        when(studySessionService.pause(eq(1L), eq(MEMBER_ID)))
                .thenThrow(new ObjectOptimisticLockingFailureException(
                        "StudySession", 1L));

        mockMvc.perform(post("/api/study-sessions/1/pause").with(csrf())
                        .with(authentication(signedIn())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("SESSION_CONCURRENT_MODIFICATION"))
                .andExpect(jsonPath("$.status").value(409));
    }
}
