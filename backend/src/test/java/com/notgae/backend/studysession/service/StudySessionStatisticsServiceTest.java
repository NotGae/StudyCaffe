
package com.notgae.backend.studysession.service;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.studyroom.domain.StudyRoom;
import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.repository.StudySessionSegmentRepository;
import com.notgae.backend.studysession.repository.projection.DailyStudyTimeProjection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.*;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudySessionStatisticsServiceTest {

    private static final UUID MEMBER_ID =
            UUID.fromString("11111111-2222-3333-4444-555555555555");

    // KST: 2026-10-16 10:00
    private static final Instant NOW =
            Instant.parse("2026-10-16T01:00:00Z");

    @Mock
    StudySessionRepository sessionRepository;

    @Mock
    StudySessionSegmentRepository segmentRepository;

    private StudySessionStatisticsService service;

    @BeforeEach
    void setUp() {
        service = serviceAt(NOW);
    }

    private StudySessionStatisticsService serviceAt(Instant at) {
        return new StudySessionStatisticsService(
                segmentRepository,
                sessionRepository,
                Clock.fixed(at, ZoneOffset.UTC)
        );
    }

    private DailyStudyTimeProjection daily(
            String date,
            long seconds
    ) {
        DailyStudyTimeProjection row =
                mock(DailyStudyTimeProjection.class);

        when(row.getStudyDate()).thenReturn(date);
        when(row.getStudySeconds()).thenReturn(seconds);

        return row;
    }


    @Test
    @DisplayName("오늘 통계: 한국 시간 기준 하루의 공부 시간을 반환한다")
    void today_success() {
        // given
        LocalDate today = LocalDate.of(2026, 10, 16);

        // Mock 데이터를 먼저 생성
        DailyStudyTimeProjection row =
                daily("2026-10-16", 3600L);

        when(segmentRepository.sumStudySecondsByDay(
                MEMBER_ID, today, today
        )).thenReturn(List.of(row));

        // when
        var response = service.getToday(MEMBER_ID);

        // then
        assertThat(response.startDate()).isEqualTo(today);
        assertThat(response.endDate()).isEqualTo(today);
        assertThat(response.totalStudySeconds()).isEqualTo(3600L);

        assertThat(response.dailyStudyTimes()).hasSize(1);
        assertThat(response.dailyStudyTimes().get(0).studySeconds())
                .isEqualTo(3600L);
    }


    @Test
    @DisplayName("이번 주 통계: 월요일부터 일요일까지 7일을 반환한다")
    void thisWeek_success() {
        // given
        LocalDate start = LocalDate.of(2026, 10, 12);
        LocalDate end = LocalDate.of(2026, 10, 18);

        when(segmentRepository.sumStudySecondsByDay(
                MEMBER_ID, start, end
        )).thenReturn(List.of());

        // when
        var response = service.getThisWeek(MEMBER_ID);

        // then
        assertThat(response.startDate()).isEqualTo(start);
        assertThat(response.endDate()).isEqualTo(end);

        assertThat(response.dailyStudyTimes()).hasSize(7);

        assertThat(response.dailyStudyTimes().get(0).date())
                .isEqualTo(start);

        assertThat(response.dailyStudyTimes().get(6).date())
                .isEqualTo(end);

        assertThat(response.totalStudySeconds()).isZero();

        assertThat(response.dailyStudyTimes())
                .allSatisfy(day ->
                        assertThat(day.studySeconds()).isZero()
                );
    }


    @Test
    @DisplayName("이번 달 통계: 자정을 넘긴 진행 중 공부 시간을 날짜별로 합산한다")
    void thisMonth_includesRunningTime() {
        // given
        // 현재 KST: 10월 16일 00:10
        Instant now = Instant.parse("2026-10-15T15:10:00Z");

        // 공부 시작 KST: 10월 15일 23:50
        Instant resumedAt =
                Instant.parse("2026-10-15T14:50:00Z");

        StudySession session = StudySession.builder()
                .member(mock(Member.class))
                .room(mock(StudyRoom.class))
                .now(resumedAt)
                .build();

        LocalDate start = LocalDate.of(2026, 10, 1);
        LocalDate end = LocalDate.of(2026, 10, 31);

        // Mock 데이터를 먼저 생성
        DailyStudyTimeProjection day15 =
                daily("2026-10-15", 300L);

        DailyStudyTimeProjection day16 =
                daily("2026-10-16", 120L);

        // Repository 반환값 설정
        when(segmentRepository.sumStudySecondsByDay(
                MEMBER_ID, start, end
        )).thenReturn(List.of(day15, day16));

        when(sessionRepository.findByMemberIdAndStatusIn(
                MEMBER_ID,
                List.of(StudySessionStatus.STUDYING)
        )).thenReturn(Optional.of(session));

        // when
        var response = serviceAt(now).getThisMonth(MEMBER_ID);

        // then
        assertThat(response.startDate()).isEqualTo(start);
        assertThat(response.endDate()).isEqualTo(end);

        assertThat(response.dailyStudyTimes()).hasSize(31);

        // 15일: 기존 300초 + 진행 중 600초
        assertThat(response.dailyStudyTimes().get(14).studySeconds())
                .isEqualTo(900L);

        // 16일: 기존 120초 + 진행 중 600초
        assertThat(response.dailyStudyTimes().get(15).studySeconds())
                .isEqualTo(720L);

        // 전체 합계
        assertThat(response.totalStudySeconds())
                .isEqualTo(1620L);
    }
    @Test
    @DisplayName("자정을 넘긴 진행 중 공부 시간도 정수 초를 보존한다")
    void thisMonth_runningTimePreservesSecondsAcrossMidnight() {
        // given
        Instant resumedAt =
                Instant.parse("2026-10-15T14:59:59.500Z");

        Instant now =
                Instant.parse("2026-10-15T15:00:00.800Z");

        StudySession session = StudySession.builder()
                .member(mock(Member.class))
                .room(mock(StudyRoom.class))
                .now(resumedAt)
                .build();

        LocalDate start = LocalDate.of(2026, 10, 1);
        LocalDate end = LocalDate.of(2026, 10, 31);

        when(segmentRepository.sumStudySecondsByDay(
                MEMBER_ID, start, end
        )).thenReturn(List.of());

        when(sessionRepository.findByMemberIdAndStatusIn(
                MEMBER_ID,
                List.of(StudySessionStatus.STUDYING)
        )).thenReturn(Optional.of(session));

        // when
        var response = serviceAt(now).getThisMonth(MEMBER_ID);

        // then
        assertThat(session.getCurrentStudySeconds(now))
                .isEqualTo(1L);

        // 10월 15일
        assertThat(response.dailyStudyTimes().get(14).studySeconds())
                .isZero();

        // 10월 16일
        assertThat(response.dailyStudyTimes().get(15).studySeconds())
                .isEqualTo(1L);

        // 전체 합계
        assertThat(response.totalStudySeconds())
                .isEqualTo(1L);
    }
}
