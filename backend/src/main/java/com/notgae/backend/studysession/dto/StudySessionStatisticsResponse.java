
package com.notgae.backend.studysession.dto;

import java.time.LocalDate;
import java.util.List;

public record StudySessionStatisticsResponse(
        LocalDate startDate,
        LocalDate endDate,
        long totalStudySeconds,
        List<DailyStudyTimeResponse> dailyStudyTimes
) {
}
