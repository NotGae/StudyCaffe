package com.notgae.backend.studysession.domain;

import com.notgae.backend.member.domain.Member;
import com.notgae.backend.studyroom.domain.StudyRoom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class StudySessionTest {

    private static final Instant START = Instant.parse("2026-10-15T01:00:00Z");
    private StudySession session;

    @BeforeEach
    void setUp() {
        session = StudySession.builder()
                .member(mock(Member.class))
                .room(mock(StudyRoom.class))
                .now(START)
                .build();
    }

    @Test
    void start_initializesStudyTimeAndStatus() {
        assertThat(session.getStatus()).isEqualTo(StudySessionStatus.STUDYING);
        assertThat(session.getStartedAt()).isEqualTo(START);
        assertThat(session.getLastResumedAt()).isEqualTo(START);
        assertThat(session.getAccumulatedSeconds()).isZero();
        assertThat(session.getCurrentStudySeconds(START.plusSeconds(45)))
                .isEqualTo(45);
    }

    @Test
    void pause_stopsAccumulation() {
        session.pause(START.plusSeconds(30 * 60));

        assertThat(session.getStatus()).isEqualTo(StudySessionStatus.PAUSED);
        assertThat(session.getLastResumedAt()).isNull();
        assertThat(session.getAccumulatedSeconds()).isEqualTo(1800);
        assertThat(session.getCurrentStudySeconds(START.plusSeconds(50 * 60)))
                .isEqualTo(1800);
    }

    @Test
    void resume_thenFinish_excludesPausedDuration() {
        session.pause(START.plusSeconds(30 * 60));
        session.resume(START.plusSeconds(40 * 60));
        session.finish(START.plusSeconds(60 * 60));

        assertThat(session.getStatus()).isEqualTo(StudySessionStatus.COMPLETED);
        assertThat(session.getAccumulatedSeconds()).isEqualTo(50 * 60);
        assertThat(session.getCurrentStudySeconds(START.plusSeconds(90 * 60)))
                .isEqualTo(50 * 60);
        assertThat(session.getEndedAt()).isEqualTo(START.plusSeconds(60 * 60));
        assertThat(session.getLastResumedAt()).isNull();
    }

    @Test
    void finish_fromPaused_keepsAccumulatedTime() {
        session.pause(START.plusSeconds(60));
        session.finish(START.plusSeconds(3600));

        assertThat(session.getAccumulatedSeconds()).isEqualTo(60);
        assertThat(session.getStatus()).isEqualTo(StudySessionStatus.COMPLETED);
    }

    @Test
    void invalidStatusTransitions_areRejected() {
        assertThatThrownBy(() -> session.resume(START.plusSeconds(1)))
                .isInstanceOf(IllegalStateException.class);

        session.pause(START.plusSeconds(10));
        assertThatThrownBy(() -> session.pause(START.plusSeconds(11)))
                .isInstanceOf(IllegalStateException.class);

        session.finish(START.plusSeconds(20));
        assertThatThrownBy(() -> session.finish(START.plusSeconds(21)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> session.resume(START.plusSeconds(22)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void backwardsTime_isRejectedWithoutMutatingSession() {
        assertThatThrownBy(() -> session.pause(START.minusSeconds(1)))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(session.getStatus()).isEqualTo(StudySessionStatus.STUDYING);
        assertThat(session.getAccumulatedSeconds()).isZero();
    }
}
