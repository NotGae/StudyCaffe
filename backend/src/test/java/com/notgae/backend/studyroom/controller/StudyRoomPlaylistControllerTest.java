package com.notgae.backend.studyroom.controller;

import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.auth.oauth2.CustomOAuth2UserService;
import com.notgae.backend.config.SecurityConfig;
import com.notgae.backend.global.exception.GlobalExceptionHandler;
import com.notgae.backend.studyroom.dto.StudyRoomPlaylistDtos.*;
import com.notgae.backend.studyroom.service.StudyRoomPlaylistService;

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

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StudyRoomPlaylistController.class)
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class
})
class StudyRoomPlaylistControllerTest {

    private static final UUID MEMBER_ID =
            UUID.fromString(
                    "11111111-2222-3333-4444-555555555555"
            );

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    StudyRoomPlaylistService playlistService;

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

    @Test
    void getPlaylist_unauthenticated() throws Exception {

        mockMvc.perform(
                get("/api/study-rooms/3/playlist")
        ).andExpect(status().isUnauthorized());

        verifyNoInteractions(playlistService);
    }

    @Test
    void getPlaylist_success() throws Exception {

        when(playlistService.getPlaylist(3L, MEMBER_ID))
                .thenReturn(
                        new PlaylistResponse(
                                3L,
                                false,
                                List.of()
                        )
                );

        mockMvc.perform(
                        get("/api/study-rooms/3/playlist")
                                .with(authentication(signedIn()))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomId").value(3))
                .andExpect(jsonPath("$.watchEnabled").value(false))
                .andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void add_success() throws Exception {

        String url =
                "https://www.youtube.com/watch?v=dQw4w9WgXcQ";

        when(playlistService.add(
                3L,
                MEMBER_ID,
                new AddRequest(url)
        )).thenReturn(
                new ItemResponse(
                        12L,
                        "dQw4w9WgXcQ",
                        0L,
                        MEMBER_ID,
                        Instant.parse("2026-10-29T04:00:00Z")
                )
        );

        mockMvc.perform(
                        post("/api/study-rooms/3/playlist/items").with(csrf())
                                .with(authentication(signedIn()))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "url": "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
                                }
                                """)
                )
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/study-rooms/3/playlist/items/12"
                ))
                .andExpect(
                        jsonPath("$.videoId")
                                .value("dQw4w9WgXcQ")
                );
    }

    @Test
    void add_blankUrl_isRejected() throws Exception {

        mockMvc.perform(
                post("/api/study-rooms/3/playlist/items").with(csrf())
                        .with(authentication(signedIn()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"\"}")
        ).andExpect(status().isBadRequest());

        verifyNoInteractions(playlistService);
    }

    @Test
    void delete_success() throws Exception {

        mockMvc.perform(
                delete("/api/study-rooms/3/playlist/items/12").with(csrf())
                        .with(authentication(signedIn()))
        ).andExpect(status().isNoContent());

        verify(playlistService).delete(
                3L,
                12L,
                MEMBER_ID
        );
    }

    @Test
    void reorder_success() throws Exception {

        when(playlistService.reorder(
                3L,
                MEMBER_ID,
                new ReorderRequest(List.of(20L, 10L))
        )).thenReturn(
                new PlaylistResponse(
                        3L,
                        true,
                        List.of()
                )
        );

        mockMvc.perform(
                        patch("/api/study-rooms/3/playlist/items/order").with(csrf())
                                .with(authentication(signedIn()))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                {
                                  "itemIds": [20, 10]
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.watchEnabled").value(true));
    }

    @Test
    void changeSettings_success() throws Exception {

        when(playlistService.changeWatchSettings(
                3L,
                MEMBER_ID,
                new WatchSettingsRequest(true)
        )).thenReturn(
                new WatchSettingsResponse(
                        3L,
                        true
                )
        );

        mockMvc.perform(
                        patch("/api/study-rooms/3/watch-settings").with(csrf())
                                .with(authentication(signedIn()))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"enabled\":true}")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomId").value(3))
                .andExpect(jsonPath("$.watchEnabled").value(true));
    }
}