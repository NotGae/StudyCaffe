
package com.notgae.backend.studysession.service;

import com.notgae.backend.studysession.domain.StudySession;
import com.notgae.backend.studysession.domain.StudySessionStatus;
import com.notgae.backend.studysession.dto.DailyStudyTimeResponse;
import com.notgae.backend.studysession.dto.StudySessionStatisticsResponse;
import com.notgae.backend.studysession.repository.StudySessionRepository;
import com.notgae.backend.studysession.repository.StudySessionSegmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(
        readOnly = true,
        isolation = Isolation.REPEATABLE_READ
)
public class StudySessionStatisticsService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    private static final List<StudySessionStatus> STUDYING_ONLY =
            List.of(StudySessionStatus.STUDYING);

    private final StudySessionSegmentRepository segmentRepository;
    private final StudySessionRepository sessionRepository;
    private final Clock clock;

    // 오늘 통계
    public StudySessionStatisticsResponse getToday(UUID memberId) {
        Instant now = clock.instant();
        LocalDate today = now.atZone(KST).toLocalDate();

        return aggregate(memberId, today, today, now);
    }

    // 이번 주 통계 (월요일 ~ 일요일)
    public StudySessionStatisticsResponse getThisWeek(UUID memberId) {
        Instant now = clock.instant();
        LocalDate today = now.atZone(KST).toLocalDate();

        LocalDate start = today.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
        );

        LocalDate end = start.plusDays(6);

        return aggregate(memberId, start, end, now);
    }

    // 이번 달 통계 (1일 ~ 마지막 날)
    public StudySessionStatisticsResponse getThisMonth(UUID memberId) {
        Instant now = clock.instant();
        LocalDate today = now.atZone(KST).toLocalDate();

        LocalDate start = today.withDayOfMonth(1);
        LocalDate end = today.with(
                TemporalAdjusters.lastDayOfMonth()
        );

        return aggregate(memberId, start, end, now);
    }

    // 날짜 범위에 대한 통계 집계
    private StudySessionStatisticsResponse aggregate(
            UUID memberId,
            LocalDate startDate,
            LocalDate endDate,
            Instant now
    ) {
        Map<LocalDate, Long> dailySeconds = new LinkedHashMap<>();

        // 1. 요청 기간의 모든 날짜를 0초로 초기화
        for (LocalDate date = startDate;
             !date.isAfter(endDate);
             date = date.plusDays(1)) {

            dailySeconds.put(date, 0L);
        }

        // 2. DB에 저장된 Segment 공부 시간 조회
        var rows = segmentRepository.sumStudySecondsByDay(
                memberId, startDate, endDate
        );

        for (var row : rows) {
            LocalDate date = LocalDate.parse(row.getStudyDate());

            if (dailySeconds.containsKey(date)) {
                dailySeconds.put(date, row.getStudySeconds());
            }
        }

        // 3. 진행 중인 공부 구간을 추가
        sessionRepository
                .findByMemberIdAndStatusIn(memberId, STUDYING_ONLY)
                .ifPresent(session ->
                        addRunningTime(session, now, dailySeconds)
                );

        // 4. 일별 응답 DTO 생성
        List<DailyStudyTimeResponse> dailyStudyTimes =
                dailySeconds.entrySet()
                        .stream()
                        .map(entry -> new DailyStudyTimeResponse(
                                entry.getKey(),
                                entry.getValue()
                        ))
                        .toList();

        // 5. 전체 공부 시간 계산
        long totalStudySeconds = dailySeconds.values()
                .stream()
                .mapToLong(Long::longValue)
                .sum();

        return new StudySessionStatisticsResponse(
                startDate,
                endDate,
                totalStudySeconds,
                dailyStudyTimes
        );
    }

    // STUDYING 세션의 아직 저장되지 않은 시간 계산
    private void addRunningTime(
            StudySession session,
            Instant now,
            Map<LocalDate, Long> dailySeconds
    ) {
        Instant resumedAt = session.getLastResumedAt();

        if (resumedAt == null || !now.isAfter(resumedAt)) {
            return;
        }

        for (LocalDate date : dailySeconds.keySet()) {

            Instant dayStart =
                    date.atStartOfDay(KST).toInstant();

            Instant dayEnd =
                    date.plusDays(1)
                            .atStartOfDay(KST)
                            .toInstant();

            Instant overlapStart =
                    resumedAt.isAfter(dayStart)
                            ? resumedAt : dayStart;

            Instant overlapEnd =
                    now.isBefore(dayEnd)
                            ? now : dayEnd;

            if (!overlapEnd.isAfter(overlapStart)) {
                continue;
            }

            // 현재 공부 구간 시작부터 날짜 경계까지의 누적 초
            long endSeconds = Duration.between(
                    resumedAt, overlapEnd
            ).getSeconds();

            long startSeconds = Duration.between(
                    resumedAt, overlapStart
            ).getSeconds();

            // 해당 날짜에 배분할 정수 초
            long seconds = endSeconds - startSeconds;

            if (seconds > 0) {
                dailySeconds.merge(date, seconds, Long::sum);
            }
        }
    }
}
