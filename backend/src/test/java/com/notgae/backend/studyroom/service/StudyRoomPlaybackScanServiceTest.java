package com.notgae.backend.studyroom.service;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.studyroom.domain.*;
import com.notgae.backend.studyroom.repository.StudyRoomRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.mockito.ArgumentMatchers;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudyRoomPlaybackScanServiceTest  {

    private static final Long ROOM_ID = 3L;
    private static final Long ITEM_ID = 10L;

    private static final Instant START =
            Instant.parse("2026-11-04T04:00:00Z");

    private static final Instant NOW =
            START.plusSeconds(130);

    @Mock
    StudyRoomRepository roomRepository;

    @Mock
    JdbcTemplate jdbcTemplate;

    private StudyRoomPlaybackScanService service;

    private StudyRoom room;
    private StudyRoomPlaylistItem item;

    @BeforeEach
    void setUp() {

        Member owner = mock(Member.class);

        room = StudyRoom.builder()
                .owner(owner)
                .name("완료 스캔 테스트")
                .description("서버 시간 검증")
                .capacity(5)
                .build();

        ReflectionTestUtils.setField(
                room, "id", ROOM_ID
        );

        room.changeWatchEnabled(true);

        item = StudyRoomPlaylistItem.of(
                room,
                owner,
                "abcdefghijk",
                0L
        );

        ReflectionTestUtils.setField(
                item, "id", ITEM_ID
        );

        item.setValidatedMetadata(
                120_000L,
                "2분 테스트 영상",
                "테스트 채널"
        );

        service = new StudyRoomPlaybackScanService(
                roomRepository,
                Clock.fixed(NOW, ZoneOffset.UTC),
                jdbcTemplate
        );
    }

    private void startPlayback() {

        item.markPlaying(START);
        room.changePlaybackItem(item);

        room.startPlayback(
                item.getVideoId(),
                0L,
                START
        );
    }

    private void stubScan() {

        when(roomRepository.findPlaybackItemRoomsAfter(
                0L,
                StudyRoomStatus.ACTIVE,
                PageRequest.of(0, 10)
        )).thenReturn(List.of(room));
    }

    @Test
    void elapsedVideo_isSelectedForCompletion() {

        startPlayback();
        stubScan();

        var result = service.scanAfter(0L, 10);

        assertThat(result.scannedCount()).isEqualTo(1);
        assertThat(result.lastScannedId()).isEqualTo(ROOM_ID);

        assertThat(result.duePlaybacks())
                .containsExactly(
                        new StudyRoomPlaybackScanService
                                .DuePlayback(
                                ROOM_ID,
                                ITEM_ID,
                                1L
                        )
                );
    }

    @Test
    void notElapsedVideo_isNotSelected() {

        startPlayback();

        // 재생 시작 후 130초가 지난 현재 시각에서
        // 영상 길이가 180초라면 완료 대상이 아님
        ReflectionTestUtils.setField(
                item,
                "durationMs",
                180_000L
        );

        stubScan();

        var result = service.scanAfter(0L, 10);

        assertThat(result.scannedCount()).isEqualTo(1);
        assertThat(result.duePlaybacks()).isEmpty();
    }

    @Test
    void pausedVideo_isNotSelected() {

        startPlayback();

        room.pausePlayback(
                START.plusSeconds(30)
        );

        stubScan();

        var result = service.scanAfter(0L, 10);

        assertThat(result.duePlaybacks()).isEmpty();
    }

    @Test
    void stoppedVideo_isNotSelected() {

        startPlayback();
        room.stopPlaybackIfVideo(item.getVideoId());

        stubScan();

        var result = service.scanAfter(0L, 10);

        assertThat(result.duePlaybacks()).isEmpty();
    }

    @Test
    void emptyBatch_returnsNoCandidates() {

        when(roomRepository.findPlaybackItemRoomsAfter(
                100L,
                StudyRoomStatus.ACTIVE,
                PageRequest.of(0, 10)
        )).thenReturn(List.of());

        var result = service.scanAfter(100L, 10);

        assertThat(result.scannedCount()).isZero();
        assertThat(result.lastScannedId()).isEqualTo(100L);
        assertThat(result.duePlaybacks()).isEmpty();
    }

    @Test
    void invalidBatchSize_isRejected() {

        assertThatThrownBy(() ->
                service.scanAfter(0L, 0)
        ).isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(roomRepository);
    }


    @Test
    void idleScan_returnsCandidatesAndPreservesQueryFilters() {
        var candidate = new StudyRoomPlaybackScanService.IdleCandidate(
                3L, 2L
        );

        when(jdbcTemplate.query(
                anyString(),
                ArgumentMatchers.<RowMapper<StudyRoomPlaybackScanService.IdleCandidate>>any(),
                eq(0L),
                eq(10)
        )).thenReturn(List.of(candidate));

        var result = service.scanIdleAfter(0L, 10);

        assertThat(result.scannedCount()).isEqualTo(1);
        assertThat(result.lastScannedId()).isEqualTo(3L);
        assertThat(result.candidates()).containsExactly(candidate);

        var sql = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).query(
                sql.capture(),
                ArgumentMatchers.<RowMapper<StudyRoomPlaybackScanService.IdleCandidate>>any(),
                eq(0L),
                eq(10)
        );

        assertThat(sql.getValue()).contains(
                "r.status = 'ACTIVE'",
                "r.watch_enabled = true",
                "r.auto_playback_enabled = true",
                "r.playback_status = 'STOPPED'",
                "r.playback_item_id IS NULL",
                "i.queue_status = 'QUEUED'",
                "ORDER BY r.id ASC",
                "LIMIT ?"
        );
    }

    @Test
    void idleScan_rejectsInvalidRangeBeforeQuery() {
        assertThatThrownBy(() -> service.scanIdleAfter(-1L, 10))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> service.scanIdleAfter(0L, 0))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> service.scanIdleAfter(0L, 1001))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(jdbcTemplate);
    }

}