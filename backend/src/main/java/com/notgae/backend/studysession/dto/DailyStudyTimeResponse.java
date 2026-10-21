
package com.notgae.backend.studysession.dto;

import java.time.LocalDate;

public record DailyStudyTimeResponse(
        LocalDate date,
        long studySeconds
) {
}
