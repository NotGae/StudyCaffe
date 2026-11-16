package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.auth.oauth2.CustomOAuth2UserService;
import com.notgae.backend.config.SecurityConfig;
import com.notgae.backend.global.exception.GlobalExceptionHandler;
import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.dto.StudyRoomPlaybackRequests.*;
import com.notgae.backend.studyroom.service.StudyRoomPlaybackService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StudyRoomPlaybackController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class
})
class StudyRoomPlaybackControllerTest {

    private static final UUID MEMBER_ID =
            UUID.fromString(
                    "11111111-2222-3333-4444-555555555555"
            );

    private static final String REVISION_HEADER = "X-Playback-Revision";

    private static final Instant NOW =
            Instant.parse("2026-10-30T09:00:00Z");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    StudyRoomPlaybackService playbackService;

    @MockitoBean
    CustomOAuth2UserService customOAuth2UserService;

    @MockitoBean
    ClientRegistrationRepository clientRegistrationRepository;

    private UsernamePasswordAuthenticationToken signedIn() {

        CustomOAuth2User principal =
                mock(CustomOAuth2User.class);

        when(principal.getMemberId()).thenReturn(MEMBER_ID);

        return new UsernamePasswordAuthenticationToken(
                principal,
                "N/A",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    private StudyRoomPlaybackSnapshot snapshot(
            StudyRoomPlaybackStatus status
    ) {
        return new StudyRoomPlaybackSnapshot(
                3L,
                status,
                status == StudyRoomPlaybackStatus.STOPPED
                        ? null : "dQw4w9WgXcQ",
                0L,
                status == StudyRoomPlaybackStatus.PLAYING
                        ? NOW : null,
                0L,
                1L,
                NOW
        );
    }

    @Test
    void getPlayback_unauthenticated() throws Exception {

        mockMvc.perform(
                get("/api/study-rooms/3/playback")
        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(playbackService);
    }

    @Test
    void getPlayback_success() throws Exception {

        when(playbackService.getPlayback(3L, MEMBER_ID))
                .thenReturn(
                        snapshot(StudyRoomPlaybackStatus.STOPPED)
                );

        mockMvc.perform(
                        get("/api/study-rooms/3/playback")
                                .with(authentication(signedIn()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomId").value(3))
                .andExpect(jsonPath("$.status").value("STOPPED"))
                .andExpect(jsonPath("$.videoId").isEmpty())
                .andExpect(jsonPath("$.revision").value(1))
                .andExpect(
                        header().string(
                                "Cache-Control",
                                containsString("no-store")
                        )
                );
    }

    @Test
    void play_success() throws Exception {

        when(playbackService.play(
                3L,
                MEMBER_ID,
                new PlayRequest(12L, 0L),
                0L
        )).thenReturn(
                snapshot(StudyRoomPlaybackStatus.PLAYING)
        );

        mockMvc.perform(
                        post("/api/study-rooms/3/playback/play").with(csrf())
                                .with(authentication(signedIn()))
                                .header(REVISION_HEADER, "0")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "itemId": 12,
                                  "positionMs": 0
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PLAYING"))
                .andExpect(
                        jsonPath("$.videoId")
                                .value("dQw4w9WgXcQ")
                );
    }

    @Test
    void play_missingItemId_isBadRequest() throws Exception {

        mockMvc.perform(
                post("/api/study-rooms/3/playback/play").with(csrf())
                        .with(authentication(signedIn()))
                        .header(REVISION_HEADER, "0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "positionMs": 0
                                }
                                """)
        ).andExpect(status().isBadRequest());

        verifyNoInteractions(playbackService);
    }

    @Test
    void pause_success() throws Exception {

        when(playbackService.pause(3L, MEMBER_ID, 0L))
                .thenReturn(
                        snapshot(StudyRoomPlaybackStatus.PAUSED)
                );

        mockMvc.perform(
                        post("/api/study-rooms/3/playback/pause").with(csrf())
                                .with(authentication(signedIn()))
                                .header(REVISION_HEADER, "0")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAUSED"));
    }

    @Test
    void resume_success() throws Exception {

        when(playbackService.resume(3L, MEMBER_ID, 0L))
                .thenReturn(
                        snapshot(StudyRoomPlaybackStatus.PLAYING)
                );

        mockMvc.perform(
                        post("/api/study-rooms/3/playback/resume").with(csrf())
                                .with(authentication(signedIn()))
                                .header(REVISION_HEADER, "0")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PLAYING"));
    }

    @Test
    void seek_success() throws Exception {

        when(playbackService.seek(
                3L,
                MEMBER_ID,
                new SeekRequest(60_000L),
                0L
        )).thenReturn(
                snapshot(StudyRoomPlaybackStatus.PAUSED)
        );

        mockMvc.perform(
                        post("/api/study-rooms/3/playback/seek").with(csrf())
                                .with(authentication(signedIn()))
                                .header(REVISION_HEADER, "0")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "positionMs": 60000
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAUSED"));
    }

    @Test
    void seek_negativePosition_isBadRequest() throws Exception {

        mockMvc.perform(
                post("/api/study-rooms/3/playback/seek").with(csrf())
                        .with(authentication(signedIn()))
                        .header(REVISION_HEADER, "0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "positionMs": -1
                                }
                                """)
        ).andExpect(status().isBadRequest());

        verifyNoInteractions(playbackService);
    }

    @Test
    void stop_success() throws Exception {

        when(playbackService.stop(3L, MEMBER_ID, 0L))
                .thenReturn(
                        snapshot(StudyRoomPlaybackStatus.STOPPED)
                );

        mockMvc.perform(
                        post("/api/study-rooms/3/playback/stop").with(csrf())
                                .with(authentication(signedIn()))
                                .header(REVISION_HEADER, "0")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("STOPPED"));
    }

    @Test
    void pause_missingRevisionHeader_isBadRequest()
            throws Exception {

        mockMvc.perform(
                        post("/api/study-rooms/3/playback/pause").with(csrf())
                                .with(authentication(signedIn()))
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(playbackService);
    }

    @Test
    void pause_invalidRevisionHeader_isBadRequest()
            throws Exception {

        mockMvc.perform(
                        post("/api/study-rooms/3/playback/pause").with(csrf())
                                .with(authentication(signedIn()))
                                .header(
                                        "X-Playback-Revision",
                                        "invalid"
                                )
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(playbackService);
    }

    @Test
    void pause_staleRevision_returnsConflict()
            throws Exception {

        when(playbackService.pause(
                3L,
                MEMBER_ID,
                1L
        )).thenThrow(
                new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "재생 상태가 변경되었습니다."
                )
        );

        mockMvc.perform(
                        post("/api/study-rooms/3/playback/pause").with(csrf())
                                .with(authentication(signedIn()))
                                .header(
                                        "X-Playback-Revision",
                                        "1"
                                )
                )
                .andExpect(status().isConflict());
    }
}