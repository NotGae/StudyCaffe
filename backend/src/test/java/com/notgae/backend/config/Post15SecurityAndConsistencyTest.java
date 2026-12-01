package com.notgae.backend.config;

import com.notgae.backend.auth.controller.CsrfController;
import com.notgae.backend.auth.oauth2.CustomOAuth2User;
import com.notgae.backend.auth.oauth2.CustomOAuth2UserService;
import com.notgae.backend.global.exception.BusinessException;
import com.notgae.backend.global.exception.ErrorCode;
import com.notgae.backend.global.exception.GlobalExceptionHandler;
import com.notgae.backend.member.controller.MemberController;
import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.member.service.MemberQueryService;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaylistItem;
import com.notgae.backend.studyroom.watch.dto.StudyRoomPlaylistDtos.ReorderRequest;
import com.notgae.backend.studyroom.repository.StudyRoomMemberRepository;
import com.notgae.backend.studyroom.watch.repository.StudyRoomPlaylistItemRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaylistAddTxService;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaylistService;
import com.notgae.backend.studyroom.watch.service.StudyRoomVideoMetadataAttemptLimiter;
import com.notgae.backend.studyroom.watch.youtube.YoutubeVideoMetadataClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {MemberController.class, CsrfController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class, MemberQueryService.class})
class Post15SecurityAndConsistencyTest {

    @Autowired MockMvc mockMvc;
    @Autowired MemberQueryService memberQueryService;

    @MockitoBean MemberRepository memberRepository;
    @MockitoBean CustomOAuth2UserService customOAuth2UserService;
    @MockitoBean ClientRegistrationRepository clientRegistrationRepository;

    private OAuth2AuthenticationToken authFor(UUID memberId) {
        CustomOAuth2User principal = new CustomOAuth2User(
                memberId,
                Map.of("sub", memberId.toString()),
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        return new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "google");
    }

    @Test
    @DisplayName("POST-15-A: 존재하지 않는 회원 조회 시 500 대신 404 MEMBER_NOT_FOUND ProblemDetail을 반환한다")
    void missingMember_returns404MemberNotFoundProblemDetail() throws Exception {
        UUID missingId = UUID.randomUUID();
        when(memberRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> memberQueryService.getMember(missingId))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.MEMBER_NOT_FOUND));

        mockMvc.perform(get("/api/me").with(authentication(authFor(missingId))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("MEMBER_NOT_FOUND"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("POST-15-B: 등록되지 않은 경로는 기본 denyAll로 차단되고 명시적 허용 경로(/api/csrf)는 유지된다")
    void unregisteredPathsDeniedByDefault_whileExplicitPathsWork() throws Exception {
        // 미인증 요청: 등록되지 않은 경로는 401로 차단
        mockMvc.perform(get("/internal-unknown-path"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isUnauthorized());

        // 인증된 요청도 등록되지 않은 경로는 403으로 차단
        mockMvc.perform(get("/internal-unknown-path").with(authentication(authFor(UUID.randomUUID()))))
                .andExpect(status().isForbidden());

        // 명시적 permitAll 경로는 정상 유지
        mockMvc.perform(get("/api/csrf"))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST-15-C: reorder()에서 PLAYING 항목 이동 시도 시 DB sort_order 변경 및 flush 이전에 409로 차단한다")
    void reorder_movingPlayingItem_rejectsBeforeDbFlushOrConstraintDefer() {
        StudyRoomRepository roomRepo = mock(StudyRoomRepository.class);
        StudyRoomMemberRepository roomMemberRepo = mock(StudyRoomMemberRepository.class);
        StudyRoomPlaylistItemRepository playlistRepo = mock(StudyRoomPlaylistItemRepository.class);
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        Clock fixedClock = Clock.fixed(Instant.parse("2026-11-27T06:00:00Z"), ZoneOffset.UTC);

        StudyRoomPlaylistService service = new StudyRoomPlaylistService(
                roomRepo,
                roomMemberRepo,
                playlistRepo,
                mock(StudyRoomPlaylistAddTxService.class),
                mock(YoutubeVideoMetadataClient.class),
                jdbcTemplate,
                publisher,
                mock(StudyRoomVideoMetadataAttemptLimiter.class),
                fixedClock
        );

        UUID ownerId = UUID.randomUUID();
        Member owner = Member.createOAuthMember("o@test.local", "방장", null, OAuthProvider.GOOGLE, "g-1");
        ReflectionTestUtils.setField(owner, "id", ownerId);

        StudyRoom room = StudyRoom.builder()
                .owner(owner)
                .name("방")
                .description("설명")
                .capacity(5)
                .build();
        ReflectionTestUtils.setField(room, "id", 1L);
        room.changeWatchEnabled(true);

        StudyRoomPlaylistItem playing = StudyRoomPlaylistItem.of(room, owner, "dQw4w9WgXcQ", 0);
        ReflectionTestUtils.setField(playing, "id", 10L);
        playing.setValidatedMetadata(600_000L, "테스트 영상", "테스트 채널");
        playing.markPlaying(fixedClock.instant());

        StudyRoomPlaylistItem queued = StudyRoomPlaylistItem.of(room, owner, "jNQXAC9IVRw", 1);
        ReflectionTestUtils.setField(queued, "id", 20L);

        when(roomRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(room));
        when(roomMemberRepo.existsByRoomIdAndMemberId(1L, ownerId)).thenReturn(true);
        when(playlistRepo.findByRoom_IdOrderBySortOrderAscIdAsc(1L)).thenReturn(List.of(playing, queued));

        assertThatThrownBy(() -> service.reorder(1L, ownerId, new ReorderRequest(List.of(20L, 10L))))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode().value()).isEqualTo(409));

        // DB 제약 지연(SET CONSTRAINTS), flush, 이벤트 발행이 전혀 일어나지 않아야 함
        verifyNoInteractions(jdbcTemplate, publisher);
        verify(playlistRepo, never()).flush();
        assertThat(playing.getSortOrder()).isEqualTo(0);
        assertThat(queued.getSortOrder()).isEqualTo(1);
    }
}
