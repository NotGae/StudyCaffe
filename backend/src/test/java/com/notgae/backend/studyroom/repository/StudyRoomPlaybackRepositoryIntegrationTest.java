package com.notgae.backend.studyroom.repository;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomPlaybackStatus;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@EnableJpaAuditing
@Testcontainers
class StudyRoomPlaybackRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("playback_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    StudyRoomRepository roomRepository;

    @Autowired
    EntityManager entityManager;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private StudyRoom room;

    private static final Instant T0 =
            Instant.parse("2026-10-30T00:00:00Z");

    @BeforeEach
    void setUp() {

        String suffix = UUID.randomUUID().toString();

        Member owner = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "playback-" + suffix + "@test.local",
                        "방장",
                        null,
                        OAuthProvider.GOOGLE,
                        "playback-" + suffix
                )
        );

        room = roomRepository.saveAndFlush(
                StudyRoom.builder()
                        .owner(owner)
                        .name("재생 상태 DB 테스트")
                        .description("Embedded 영속성")
                        .capacity(5)
                        .build()
        );
    }

    @Test
    void newRoom_defaultsToStopped() {

        entityManager.clear();

        StudyRoom loaded = roomRepository
                .findById(room.getId())
                .orElseThrow();

        var snapshot = loaded.playbackSnapshot(T0);

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.STOPPED);

        assertThat(snapshot.videoId()).isNull();
        assertThat(snapshot.currentPositionMs()).isZero();
        assertThat(snapshot.revision()).isZero();
    }

    @Test
    void playbackState_isPersistedAndReloaded() {

        room.changeWatchEnabled(true);

        room.startPlayback(
                "dQw4w9WgXcQ",
                30_000L,
                T0
        );

        roomRepository.flush();
        entityManager.clear();

        StudyRoom loaded = roomRepository
                .findById(room.getId())
                .orElseThrow();

        var snapshot = loaded.playbackSnapshot(
                T0.plusSeconds(10)
        );

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(snapshot.videoId())
                .isEqualTo("dQw4w9WgXcQ");

        assertThat(snapshot.basePositionMs())
                .isEqualTo(30_000L);

        assertThat(snapshot.currentPositionMs())
                .isEqualTo(40_000L);

        assertThat(snapshot.revision()).isEqualTo(1L);
    }

    @Test
    void pauseAndResume_arePersisted() {

        room.changeWatchEnabled(true);
        room.startPlayback("dQw4w9WgXcQ", 0L, T0);
        room.pausePlayback(T0.plusSeconds(10));

        roomRepository.flush();
        entityManager.clear();

        StudyRoom loaded = roomRepository
                .findById(room.getId())
                .orElseThrow();

        var paused = loaded.playbackSnapshot(
                T0.plusSeconds(100)
        );

        assertThat(paused.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(paused.currentPositionMs())
                .isEqualTo(10_000L);

        loaded.resumePlayback(T0.plusSeconds(100));

        roomRepository.flush();
        entityManager.clear();

        StudyRoom resumedRoom = roomRepository
                .findById(room.getId())
                .orElseThrow();

        var resumed = resumedRoom.playbackSnapshot(
                T0.plusSeconds(105)
        );

        assertThat(resumed.status())
                .isEqualTo(StudyRoomPlaybackStatus.PLAYING);

        assertThat(resumed.currentPositionMs())
                .isEqualTo(15_000L);

        assertThat(resumed.revision()).isEqualTo(3L);
    }

    @Test
    void watchDisabled_persistsPausedPlayback() {

        room.changeWatchEnabled(true);
        room.enableAutoPlayback();
        room.startPlayback("dQw4w9WgXcQ", 0L, T0);

        room.changeWatchEnabled(false, T0.plusSeconds(10));

        roomRepository.flush();
        entityManager.clear();

        StudyRoom loaded = roomRepository
                .findById(room.getId())
                .orElseThrow();

        var snapshot = loaded.playbackSnapshot(
                T0.plusSeconds(100)
        );

        assertThat(loaded.isWatchEnabled()).isFalse();

        assertThat(snapshot.status())
                .isEqualTo(StudyRoomPlaybackStatus.PAUSED);

        assertThat(loaded.isAutoPlaybackEnabled()).isFalse();
        assertThat(snapshot.videoId()).isEqualTo("dQw4w9WgXcQ");
        assertThat(snapshot.anchorAt()).isNull();
        assertThat(snapshot.currentPositionMs()).isEqualTo(10_000L);
        assertThat(snapshot.revision()).isEqualTo(2L);
    }

    @Test
    void databaseRejectsInconsistentPlaybackState() {

        // STOPPED 이외의 상태인데 영상 ID가 NULL이면
        // DB CHECK 제약이 거부해야 한다.
        assertThatThrownBy(
                () -> jdbcTemplate.update(
                        """
                        UPDATE study_rooms
                        SET playback_status = 'PLAYING',
                            playback_video_id = NULL
                        WHERE id = ?
                        """,
                        room.getId()
                )
        ).isInstanceOf(DataAccessException.class);
    }
}