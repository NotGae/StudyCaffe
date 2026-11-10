package com.notgae.backend.studyroom.repository;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.member.domain.OAuthProvider;
import com.notgae.backend.member.repository.MemberRepository;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studyroom.domain.StudyRoomPlaylistItem;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.jdbc.core.JdbcTemplate;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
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
class StudyRoomPlaylistItemRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("playlist_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    StudyRoomPlaylistItemRepository playlistRepository;

    @Autowired
    StudyRoomRepository roomRepository;

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private Member owner;
    private StudyRoom room;

    @BeforeEach
    void setUp() {

        String suffix = UUID.randomUUID().toString();

        owner = memberRepository.saveAndFlush(
                Member.createOAuthMember(
                        "playlist-" + suffix + "@test.local",
                        "재생목록 방장",
                        null,
                        OAuthProvider.GOOGLE,
                        "playlist-" + suffix
                )
        );

        room = roomRepository.saveAndFlush(
                StudyRoom.builder()
                        .owner(owner)
                        .name("유튜브 재생목록 테스트")
                        .description("PostgreSQL 통합 테스트")
                        .capacity(5)
                        .build()
        );
    }

    private StudyRoomPlaylistItem createItem(
            String videoId,
            long sortOrder
    ) {
        return StudyRoomPlaylistItem.of(
                room,
                owner,
                videoId,
                sortOrder
        );
    }

    // ==========================================
    // 1. 기본값 OFF
    // ==========================================

    @Test
    void newRoom_watchEnabledDefaultsFalse() {

        Boolean enabled = jdbcTemplate.queryForObject(
                """
                SELECT watch_enabled
                FROM study_rooms
                WHERE id = ?
                """,
                Boolean.class,
                room.getId()
        );

        assertThat(enabled).isFalse();
    }

    // ==========================================
    // 2. 영상 저장 및 순서대로 조회
    // ==========================================

    @Test
    void playlistItems_areSavedAndOrdered() {

        room.changeWatchEnabled(true);
        roomRepository.flush();

        StudyRoomPlaylistItem first =
                createItem("dQw4w9WgXcQ", 0L);

        StudyRoomPlaylistItem second =
                createItem("jNQXAC9IVRw", 1L);

        playlistRepository.saveAllAndFlush(
                List.of(first, second)
        );

        List<StudyRoomPlaylistItem> result =
                playlistRepository
                        .findByRoom_IdOrderBySortOrderAscIdAsc(
                                room.getId()
                        );

        assertThat(result)
                .extracting(
                        StudyRoomPlaylistItem::getVideoId
                )
                .containsExactly(
                        "dQw4w9WgXcQ",
                        "jNQXAC9IVRw"
                );

        assertThat(
                playlistRepository.findMaxSortOrderByRoomId(
                        room.getId()
                )
        ).isEqualTo(1L);

        assertThat(
                playlistRepository.existsByRoom_IdAndVideoId(
                        room.getId(),
                        "dQw4w9WgXcQ"
                )
        ).isTrue();
    }

    // ==========================================
    // 3. 같은 방의 중복 영상 차단
    // ==========================================

    @Test
    void duplicateVideoInSameRoom_isRejected() {

        room.changeWatchEnabled(true);
        roomRepository.flush();

        playlistRepository.saveAndFlush(
                createItem("dQw4w9WgXcQ", 0L)
        );

        assertThatThrownBy(
                () -> playlistRepository.saveAndFlush(
                        createItem("dQw4w9WgXcQ", 1L)
                )
        ).isInstanceOf(
                DataIntegrityViolationException.class
        );
    }

    // ==========================================
    // 4. 같은 방의 순서 중복 차단
    // ==========================================

    @Test
    void duplicateSortOrderInSameRoom_isRejected() {

        room.changeWatchEnabled(true);
        roomRepository.flush();

        playlistRepository.saveAndFlush(
                createItem("dQw4w9WgXcQ", 0L)
        );

        assertThatThrownBy(
                () -> playlistRepository.saveAndFlush(
                        createItem("jNQXAC9IVRw", 0L)
                )
        ).isInstanceOf(
                DataIntegrityViolationException.class
        );
    }

    // ==========================================
    // 5. 순서 교환 가능 여부
    // ==========================================

    @Test
    void sortOrder_canBeSwappedWithDeferredConstraint() {

        room.changeWatchEnabled(true);
        roomRepository.flush();

        StudyRoomPlaylistItem first =
                playlistRepository.saveAndFlush(
                        createItem("dQw4w9WgXcQ", 0L)
                );

        StudyRoomPlaylistItem second =
                playlistRepository.saveAndFlush(
                        createItem("jNQXAC9IVRw", 1L)
                );

        // 현재 테스트 트랜잭션에서만
        // 순서 Unique 검사 시점을 지연
        jdbcTemplate.execute(
                "SET CONSTRAINTS uk_room_playlist_sort_order DEFERRED"
        );

        first.changeSortOrder(1L);
        second.changeSortOrder(0L);

        playlistRepository.flush();

        // 최종 순서의 유일성을 지금 검증
        jdbcTemplate.execute(
                "SET CONSTRAINTS uk_room_playlist_sort_order IMMEDIATE"
        );

        List<StudyRoomPlaylistItem> result =
                playlistRepository
                        .findByRoom_IdOrderBySortOrderAscIdAsc(
                                room.getId()
                        );

        assertThat(result)
                .extracting(
                        StudyRoomPlaylistItem::getVideoId
                )
                .containsExactly(
                        "jNQXAC9IVRw",
                        "dQw4w9WgXcQ"
                );
    }
}