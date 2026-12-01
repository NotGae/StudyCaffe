package com.notgae.backend.studyroom.filter;

import com.notgae.backend.studyroom.watch.filter.StudyRoomRecoveryGateFilter;

import com.notgae.backend.studyroom.watch.service.StudyRoomRecoveryGate;

import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.*;

class StudyRoomRecoveryGateFilterTest {

    @Test
    void recoveryInProgress_blocksStudyRoomRequests()
            throws Exception {

        StudyRoomRecoveryGate gate =
                new StudyRoomRecoveryGate(true);

        StudyRoomRecoveryGateFilter filter =
                new StudyRoomRecoveryGateFilter(gate);

        var request = new MockHttpServletRequest(
                "POST",
                "/api/study-rooms/3/auto-playback/start"
        );

        var response = new MockHttpServletResponse();

        AtomicBoolean executed = new AtomicBoolean(false);

        filter.doFilter(
                request,
                response,
                (req, res) -> executed.set(true)
        );

        assertThat(response.getStatus()).isEqualTo(503);

        assertThat(response.getHeader("Retry-After"))
                .isEqualTo("2");

        assertThat(executed.get()).isFalse();
    }

    @Test
    void recoveryCompleted_allowsStudyRoomRequests()
            throws Exception {

        StudyRoomRecoveryGate gate =
                new StudyRoomRecoveryGate(true);

        gate.markCompleted();

        StudyRoomRecoveryGateFilter filter =
                new StudyRoomRecoveryGateFilter(gate);

        var request = new MockHttpServletRequest(
                "POST",
                "/api/study-rooms/3/auto-playback/start"
        );

        var response = new MockHttpServletResponse();

        AtomicBoolean executed = new AtomicBoolean(false);

        filter.doFilter(
                request,
                response,
                (req, res) -> executed.set(true)
        );

        assertThat(executed.get()).isTrue();
    }
}