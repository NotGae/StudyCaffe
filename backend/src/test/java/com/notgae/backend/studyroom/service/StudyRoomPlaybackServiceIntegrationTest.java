package com.notgae.backend.studyroom.service;

import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaybackStatus;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaybackStopReason;
import com.notgae.backend.studyroom.watch.domain.StudyRoomQueueFinalStatus;
import com.notgae.backend.studyroom.watch.service.StudyRoomAutoPlaybackControlService;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaybackService;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaylistService;
import com.notgae.backend.studyroom.watch.service.StudyRoomVideoMetadataAttemptLimiter;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.watch.dto.StudyRoomPlaybackRequests.PlayRequest;
import com.notgae.backend.studyroom.watch.dto.StudyRoomPlaylistDtos.*;
import com.notgae.backend.studyroom.watch.repository.StudyRoomPlaylistHistoryRepository;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import com.notgae.backend.studyroom.watch.youtube.ValidatedYoutubeVideo;
import com.notgae.backend.studyroom.watch.youtube.YoutubeVideoMetadataClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;

@Testcontainers
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true",
                "spring.security.oauth2.client.registration.google.client-id=test",
                "spring.security.oauth2.client.registration.google.client-secret=test",
                "spring.security.oauth2.client.registration.naver.client-id=test",
                "spring.security.oauth2.client.registration.naver.client-secret=test"
        }
)
@Import(
        StudyRoomPlaybackServiceIntegrationTest.TestConfig.class
)
class StudyRoomPlaybackServiceIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("playback_service_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestConfig {

        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager(
                    "studyRoomDetail"
            );
        }
    }

    @Autowired MemberRepository memberRepository;
    @Autowired StudyRoomRepository roomRepository;
    @Autowired StudyRoomService roomService;
    @Autowired StudyRoomPlaylistService playlistService;
    @Autowired StudyRoomPlaybackService playbackService;

    @Autowired
    StudyRoomAutoPlaybackControlService autoControlService;

    @Autowired
    StudyRoomOwnerConnectionRegistry ownerConnectionRegistry;

    @Autowired
    StudyRoomPlaylistHistoryRepository historyRepository;

    private String ownerConnectionId;

    @MockitoBean
    RoomJoinAttemptLimiter joinAttemptLimiter;

    @MockitoBean
    private YoutubeVideoMetadataClient youtubeClient;

    @MockitoBean
    private StudyRoomVideoMetadataAttemptLimiter metadataAttemptLimiter;

    private UUID ownerId;
    private UUID guestId;
    private Long roomId;
    private Long itemId;

    @BeforeEach
    void setUp() {
        lenient().when(youtubeClient.validate(anyString()))
                .thenAnswer(invocation -> {

                    String videoId = invocation.getArgument(0);

                    return new ValidatedYoutubeVideo(
                            videoId,
                            "테스트 영상",
                            "테스트 채널",
                            600_000L
                    );
                });

        String suffix = UUID.randomUUID().toString();

        Member owner = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "playback-owner-" + suffix + "@test.local",
                        "방장",
                        null,
                        OAuthProvider.GOOGLE,
                        "playback-owner-" + suffix
                )
        );

        Member guest = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "playback-guest-" + suffix + "@test.local",
                        "회원",
                        null,
                        OAuthProvider.GOOGLE,
                        "playback-guest-" + suffix
                )
        );

        ownerId = owner.getId();
        guestId = guest.getId();

        roomId = roomService.create(
                ownerId,
                new StudyRoomCreateRequest(
                        "재생 Service 통합 테스트",
                        "실제 DB 저장 테스트",
                        5
                )
        ).id();

        roomService.join(roomId, guestId);

        playlistService.changeWatchSettings(
                roomId,
                ownerId,
                new WatchSettingsRequest(true)
        );

        itemId = playlistService.add(
                roomId,
                guestId,
                new AddRequest(
                        "https://youtu.be/dQw4w9WgXcQ"
                )
        ).id();

        ownerConnectionId = "integration-owner-" + UUID.randomUUID();

        ownerConnectionRegistry.connected(
                ownerConnectionId,
                ownerId
        );
    }

    @AfterEach
    void tearDown() {

        if (ownerConnectionId != null) {
            ownerConnectionRegistry.disconnected(
                    ownerConnectionId
            );
        }
    }

    @Test
    void autoPlaybackStartAndStop_arePersisted() {

        // 자동재생 시작
        var playing = autoControlService.start(
                roomId,
                ownerId,
                0L, // expectedPlaybackRevision
                0L  // expectedAutoPlaybackRevision
        );

        assertThat(playing.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(playing.videoId())
                .isEqualTo("dQw4w9WgXcQ");

        assertThat(playing.autoPlaybackEnabled())
                .isTrue();

        // 실제 PostgreSQL에서 다시 조회
        var persisted = roomRepository
                .findById(roomId)
                .orElseThrow()
                .playbackSnapshot(Instant.now());

        assertThat(persisted.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(persisted.videoId())
                .isEqualTo("dQw4w9WgXcQ");

        assertThat(persisted.revision())
                .isEqualTo(playing.revision());

        // 자동재생 중지
        var paused = autoControlService.stop(
                roomId,
                ownerId,
                playing.revision(),
                playing.autoPlaybackRevision()
        );

        assertThat(paused.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(paused.autoPlaybackEnabled())
                .isFalse();

        assertThat(paused.stopReason())
                .isEqualTo(StudyRoomPlaybackStopReason.MANUAL);

        // 중지된 상태도 실제 PostgreSQL에서 다시 조회
        var reloadedRoom = roomRepository
                .findById(roomId)
                .orElseThrow();

        var reloaded = reloadedRoom.playbackSnapshot(
                Instant.now()
        );

        assertThat(reloaded.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(reloaded.videoId())
                .isEqualTo("dQw4w9WgXcQ");

        assertThat(reloaded.anchorAt()).isNull();

        assertThat(reloaded.revision())
                .isEqualTo(playing.revision() + 1);

        assertThat(reloadedRoom.isAutoPlaybackEnabled())
                .isFalse();

        // 현재 대기열 영상은 그대로 유지
        assertThat(reloadedRoom.getPlaybackItem())
                .isNotNull();

        assertThat(reloadedRoom.getPlaybackItem().getId())
                .isEqualTo(itemId);
    }

    @Test
    void deletingPlayingVideo_isRejected_thenOwnerCanSkip() {

        // 1. FIFO 영상 자동 시작
        var playing = autoControlService.start(
                roomId,
                ownerId,
                0L,
                0L
        );

        assertThat(playing.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        // 2. 재생 중인 영상은 DELETE로 제거할 수 없음
        assertThatThrownBy(() ->
                playlistService.delete(
                        roomId,
                        itemId,
                        ownerId
                )
        ).isInstanceOfSatisfying(
                ResponseStatusException.class,
                ex -> assertThat(ex.getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT)
        );

        // DELETE 실패 이후에도 현재 영상은 유지
        var afterRejectedDelete = playbackService.getPlayback(
                roomId,
                guestId
        );

        assertThat(afterRejectedDelete.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(afterRejectedDelete.revision())
                .isEqualTo(playing.revision());

        // 3. 방장이 명시적으로 SKIP 요청
        var skipped = autoControlService.skip(
                roomId,
                ownerId,
                playing.revision(),
                playing.autoPlaybackRevision()
        );

        assertThat(skipped.status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        // 4. 현재 재생 상태 초기화 확인
        var snapshot = playbackService.getPlayback(
                roomId,
                guestId
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(snapshot.videoId()).isNull();
        assertThat(snapshot.currentPositionMs()).isZero();

        assertThat(snapshot.revision())
                .isEqualTo(playing.revision() + 1);

        // 5. 활성 대기열에서 제거
        assertThat(
                playlistService.getPlaylist(roomId, guestId).items()
        ).isEmpty();

        // 6. 건너뛰기 이력 보존
        var history = historyRepository
                .findByOriginalItemId(itemId)
                .orElseThrow();

        assertThat(history.getFinalStatus())
                .isEqualTo(StudyRoomQueueFinalStatus.SKIPPED);

        // 7. 자동재생 설정은 ON 유지
        assertThat(skipped.autoPlaybackEnabled()).isTrue();
    }

    @Test
    void guest_canReadButCannotControl() {

        assertThatCode(
                () -> playbackService.getPlayback(
                        roomId,
                        guestId
                )
        ).doesNotThrowAnyException();

        assertThatThrownBy(
                () -> playbackService.play(
                        roomId,
                        guestId,
                        new PlayRequest(itemId, 0L),
                        0L
                )
        ).isInstanceOf(
                com.notgae.backend.global.exception.BusinessException.class
        );

        var snapshot = playbackService.getPlayback(
                roomId,
                ownerId
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);
    }
}