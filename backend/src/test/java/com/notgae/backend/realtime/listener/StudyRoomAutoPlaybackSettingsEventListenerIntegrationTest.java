package com.notgae.backend.realtime.listener;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.realtime.event.StudyRoomAutoPlaybackSettingsChangedEvent;
import com.notgae.backend.realtime.presence.service.StudyRoomOwnerConnectionRegistry;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaybackStatus;
import com.notgae.backend.studyroom.watch.domain.StudyRoomPlaybackStopReason;
import com.notgae.backend.studyroom.dto.StudyRoomCreateRequest;
import com.notgae.backend.studyroom.watch.dto.StudyRoomPlaylistDtos.AddRequest;
import com.notgae.backend.studyroom.watch.dto.StudyRoomPlaylistDtos.WatchSettingsRequest;
import com.notgae.backend.studyroom.service.RoomJoinAttemptLimiter;
import com.notgae.backend.studyroom.watch.service.StudyRoomAutoPlaybackControlService;
import com.notgae.backend.studyroom.watch.service.StudyRoomOwnerOfflineTxService;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaybackService;
import com.notgae.backend.studyroom.watch.service.StudyRoomPlaylistService;
import com.notgae.backend.studyroom.service.StudyRoomService;
import com.notgae.backend.studyroom.watch.service.StudyRoomVideoMetadataAttemptLimiter;
import com.notgae.backend.studyroom.watch.youtube.ValidatedYoutubeVideo;
import com.notgae.backend.studyroom.watch.youtube.YoutubeVideoMetadataClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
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
@Import(StudyRoomAutoPlaybackSettingsEventListenerIntegrationTest.TestConfig.class)
class StudyRoomAutoPlaybackSettingsEventListenerIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("auto_playback_event_test")
                    .withUsername("test")
                    .withPassword("test");

    @TestConfiguration(proxyBeanMethods = false)
    static class TestConfig {
        @Bean
        @Primary
        CacheManager testCacheManager() {
            return new ConcurrentMapCacheManager("studyRoomDetail");
        }
    }

    @Autowired MemberRepository memberRepository;
    @Autowired StudyRoomService roomService;
    @Autowired StudyRoomPlaylistService playlistService;
    @Autowired StudyRoomPlaybackService playbackService;
    @Autowired StudyRoomAutoPlaybackControlService autoPlayback;
    @Autowired StudyRoomOwnerOfflineTxService ownerOfflineTxService;
    @Autowired StudyRoomOwnerConnectionRegistry registry;
    @Autowired TransactionTemplate transactionTemplate;
    @Autowired StudyRoomRealtimeEventListener settingsEventListener;

    @MockitoBean SimpMessagingTemplate messagingTemplate;
    @MockitoBean RoomJoinAttemptLimiter joinAttemptLimiter;
    @MockitoBean YoutubeVideoMetadataClient youtubeClient;
    @MockitoBean StudyRoomVideoMetadataAttemptLimiter metadataAttemptLimiter;

    private final String ownerSession = UUID.randomUUID().toString();
    private UUID ownerId;
    private UUID guestId;
    private Long roomId;

    @BeforeEach
    void setUp() {
        lenient().when(youtubeClient.validate(anyString()))
                .thenAnswer(inv -> new ValidatedYoutubeVideo(
                        inv.getArgument(0), "테스트 영상", "테스트 채널", 600_000L
                ));

        String suffix = UUID.randomUUID().toString();
        Member owner = memberRepository.saveAndFlush(Member.createOAuthMember(
                "ap-owner-" + suffix + "@test.local", "방장", null,
                OAuthProvider.GOOGLE, "ap-owner-" + suffix
        ));
        Member guest = memberRepository.saveAndFlush(Member.createOAuthMember(
                "ap-guest-" + suffix + "@test.local", "회원", null,
                OAuthProvider.GOOGLE, "ap-guest-" + suffix
        ));

        ownerId = owner.getId();
        guestId = guest.getId();
        registry.connected(ownerSession, ownerId);

        roomId = roomService.create(
                ownerId,
                new StudyRoomCreateRequest("POST-09 테스트 방", "AFTER_COMMIT 예외 격리", 5)
        ).id();
        roomService.join(roomId, guestId);
        playlistService.changeWatchSettings(roomId, ownerId, new WatchSettingsRequest(true));
        playlistService.add(roomId, guestId, new AddRequest("https://youtu.be/dQw4w9WgXcQ"));

        clearInvocations(messagingTemplate);
    }

    @AfterEach
    void tearDown() {
        registry.disconnected(ownerSession);
    }

    private String autoPlaybackTopic() {
        return "/topic/rooms/" + roomId + "/auto-playback";
    }

    private String playbackTopic() {
        return "/topic/rooms/" + roomId + "/playback";
    }

    @Test
    @DisplayName("POST-09: 정상 커밋 시 AFTER_COMMIT에서 auto-playback STOMP 알림이 1회 발행된다")
    void normalCommit_broadcastsAutoPlaybackSettingsAfterCommitOnce() {
        var before = autoPlayback.get(roomId, ownerId);

        var started = transactionTemplate.execute(tx -> {
            var res = autoPlayback.start(roomId, ownerId, before.revision(), before.autoPlaybackRevision());
            verify(messagingTemplate, never()).convertAndSend(eq(autoPlaybackTopic()), any(Object.class));
            return res;
        });

        assertThat(started).isNotNull();
        verify(messagingTemplate, times(1)).convertAndSend(
                eq(autoPlaybackTopic()),
                eq(new StudyRoomRealtimeEventListener.SettingsChangedMessage(
                        roomId,
                        "AUTO_PLAYBACK_SETTINGS_CHANGED"
                ))
        );
    }

    @Test
    @DisplayName("POST-09: auto-playback STOMP 전송 실패 시 예외가 전파되지 않고 DB 커밋·타 AFTER_COMMIT 이벤트·REST 복구가 유지된다")
    void brokerFailureOnAutoPlaybackSettings_doesNotPropagateAndPreservesDbAndOtherEvents(CapturedOutput output) {
        var before = autoPlayback.get(roomId, ownerId);

        doThrow(new IllegalStateException("Simulated STOMP broker failure"))
                .when(messagingTemplate)
                .convertAndSend(eq(autoPlaybackTopic()), any(Object.class));

        // 1. 호출자에게 예외가 전파되지 않아야 함
        var started = autoPlayback.start(roomId, ownerId, before.revision(), before.autoPlaybackRevision());
        assertThat(started.status()).isEqualTo(StudyRoomPlaybackStatus.PLAYING);
        assertThat(started.revision()).isEqualTo(before.revision() + 1);
        assertThat(started.autoPlaybackRevision()).isEqualTo(before.autoPlaybackRevision() + 1);

        // 2. auto-playback 알림은 1회만 시도(중복 발행/자동 재시도 없음) 및 WARN 로그 기록(TransactionSynchronization ERROR 없음)
        verify(messagingTemplate, times(1)).convertAndSend(
                eq(autoPlaybackTopic()),
                eq(new StudyRoomRealtimeEventListener.SettingsChangedMessage(
                        roomId,
                        "AUTO_PLAYBACK_SETTINGS_CHANGED"
                ))
        );
        assertThat(output.getOut())
                .contains("Auto-playback settings notification failed: roomId=" + roomId)
                .doesNotContain("TransactionSynchronization.afterCompletion threw exception");

        // 3. 동일 트랜잭션의 다른 AFTER_COMMIT 이벤트(PLAYBACK_CHANGED)도 정상 발행
        verify(messagingTemplate, times(1)).convertAndSend(
                eq(playbackTopic()),
                eq(new StudyRoomRealtimeEventListener.PlaybackChangedMessage(
                        roomId,
                        "PLAYBACK_CHANGED",
                        started.revision()
                ))
        );

        // 4. DB 커밋 결과가 유지되어 REST 상태 조회로 최신 revision 복구 가능
        var restAuto = autoPlayback.get(roomId, guestId);
        assertThat(restAuto.autoPlaybackEnabled()).isTrue();
        assertThat(restAuto.status()).isEqualTo(StudyRoomPlaybackStatus.PLAYING);
        assertThat(restAuto.revision()).isEqualTo(started.revision());
        assertThat(restAuto.autoPlaybackRevision()).isEqualTo(started.autoPlaybackRevision());

        var restPlayback = playbackService.getPlayback(roomId, guestId);
        assertThat(restPlayback.status()).isEqualTo(StudyRoomPlaybackStatus.PLAYING);
        assertThat(restPlayback.revision()).isEqualTo(started.revision());
    }

    @Test
    @DisplayName("POST-09: 리스너 직접 호출 시에도 convertAndSend RuntimeException을 격리한다")
    void directListenerCall_isolatesRuntimeException(CapturedOutput output) {
        doThrow(new IllegalStateException("Direct broker failure"))
                .when(messagingTemplate)
                .convertAndSend(eq(autoPlaybackTopic()), any(Object.class));

        settingsEventListener.onSettingsChanged(new StudyRoomAutoPlaybackSettingsChangedEvent(roomId));

        verify(messagingTemplate, times(1)).convertAndSend(eq(autoPlaybackTopic()), any(Object.class));
        assertThat(output.getOut()).contains("Auto-playback settings notification failed: roomId=" + roomId);
    }

    @Test
    @DisplayName("POST-09: 방장 오프라인 일시정지 커밋 후 auto-playback 브로커 실패 시 거짓 DB 실패 예외가 전파되지 않는다")
    void ownerOfflinePause_autoPlaybackBrokerFailure_preservesCommitWithoutThrowing() {
        var before = autoPlayback.get(roomId, ownerId);
        var started = autoPlayback.start(roomId, ownerId, before.revision(), before.autoPlaybackRevision());
        clearInvocations(messagingTemplate);

        doThrow(new IllegalStateException("Simulated STOMP broker failure"))
                .when(messagingTemplate)
                .convertAndSend(eq(autoPlaybackTopic()), any(Object.class));

        boolean changed = ownerOfflineTxService.pauseForOwnerOffline(roomId, ownerId);
        assertThat(changed).isTrue();

        verify(messagingTemplate, times(1)).convertAndSend(eq(autoPlaybackTopic()), any(Object.class));
        verify(messagingTemplate, times(1)).convertAndSend(
                eq(playbackTopic()),
                eq(new StudyRoomRealtimeEventListener.PlaybackChangedMessage(
                        roomId,
                        "PLAYBACK_CHANGED",
                        started.revision() + 1
                ))
        );

        var restAuto = autoPlayback.get(roomId, guestId);
        assertThat(restAuto.status()).isEqualTo(StudyRoomPlaybackStatus.PAUSED);
        assertThat(restAuto.stopReason()).isEqualTo(StudyRoomPlaybackStopReason.OWNER_OFFLINE);
        assertThat(restAuto.revision()).isEqualTo(started.revision() + 1);
    }
}
