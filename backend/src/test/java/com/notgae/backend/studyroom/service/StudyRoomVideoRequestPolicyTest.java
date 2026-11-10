package com.notgae.backend.studyroom.service;

import com.notgae.backend.studyroom.domain.StudyRoomVisibility;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.*;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

class StudyRoomVideoRequestPolicyTest {

    private final StudyRoomVideoRequestPolicy publicPolicy =
            StudyRoomVideoRequestPolicy.from(
                    StudyRoomVisibility.PUBLIC
            );

    private final StudyRoomVideoRequestPolicy privatePolicy =
            StudyRoomVideoRequestPolicy.from(
                    StudyRoomVisibility.PRIVATE
            );

    private static final Instant NOW =
            Instant.parse("2026-11-03T05:00:00Z");

    @Test
    void publicPolicy_hasCorrectLimits() {

        assertThat(publicPolicy.maxMemberItems()).isEqualTo(3);
        assertThat(publicPolicy.maxRoomItems()).isEqualTo(20);

        assertThat(publicPolicy.requestInterval())
                .isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void privatePolicy_hasCorrectLimits() {

        assertThat(privatePolicy.maxMemberItems()).isEqualTo(5);
        assertThat(privatePolicy.maxRoomItems()).isEqualTo(30);

        assertThat(privatePolicy.requestInterval())
                .isEqualTo(Duration.ofSeconds(10));
    }

    @Test
    void publicVideo_exactly15Minutes_isAllowed() {

        assertThatCode(() ->
                publicPolicy.validateDuration(900_000L)
        ).doesNotThrowAnyException();
    }

    @Test
    void publicVideo_over15Minutes_isAllowed() {

        assertThatCode(() ->
                publicPolicy.validateDuration(900_001L)
        ).doesNotThrowAnyException();
    }

    @Test
    void privateVideo_exactly30Minutes_isAllowed() {

        assertThatCode(() ->
                privatePolicy.validateDuration(1_800_000L)
        ).doesNotThrowAnyException();
    }

    @Test
    void privateVideo_over30Minutes_isAllowed() {

        assertThatCode(() ->
                privatePolicy.validateDuration(1_800_001L)
        ).doesNotThrowAnyException();
    }

    @Test
    void longVideos_areAllowedForAllVisibilities() {
        for (StudyRoomVisibility visibility : StudyRoomVisibility.values()) {
            StudyRoomVideoRequestPolicy policy = StudyRoomVideoRequestPolicy.from(visibility);
            for (long durationMs : new long[]{Duration.ofHours(12).toMillis(), Long.MAX_VALUE}) {
                assertThatCode(() -> policy.validate(durationMs, 0, 0, null, NOW))
                        .doesNotThrowAnyException();
            }
        }
    }

    @Test
    void nonPositiveDuration_isRejectedForAllVisibilities() {
        for (StudyRoomVisibility visibility : StudyRoomVisibility.values()) {
            StudyRoomVideoRequestPolicy policy = StudyRoomVideoRequestPolicy.from(visibility);
            for (long durationMs : new long[]{0L, -1L}) {
                assertRejected(HttpStatus.UNPROCESSABLE_ENTITY,
                        () -> policy.validate(durationMs, 0, 0, null, NOW));
            }
        }
    }

    @Test
    void memberLimitReached_isRejected() {

        assertRejected(HttpStatus.CONFLICT, () ->
                publicPolicy.validateCapacity(5, 3)
        );
    }

    @Test
    void roomLimitReached_isRejected() {

        assertRejected(HttpStatus.CONFLICT, () ->
                publicPolicy.validateCapacity(20, 1)
        );
    }

    @Test
    void belowCapacity_isAllowed() {

        assertThatCode(() ->
                publicPolicy.validateCapacity(19, 2)
        ).doesNotThrowAnyException();
    }

    @Test
    void firstRequest_isAllowed() {

        assertThatCode(() ->
                publicPolicy.validateInterval(null, NOW)
        ).doesNotThrowAnyException();
    }

    @Test
    void publicRequest_before30Seconds_isRejected() {

        Instant lastAcceptedAt =
                NOW.minusMillis(29_999);

        assertRejected(HttpStatus.TOO_MANY_REQUESTS, () ->
                publicPolicy.validateInterval(
                        lastAcceptedAt,
                        NOW
                )
        );
    }

    @Test
    void publicRequest_exactly30Seconds_isAllowed() {

        Instant lastAcceptedAt =
                NOW.minusSeconds(30);

        assertThatCode(() ->
                publicPolicy.validateInterval(
                        lastAcceptedAt,
                        NOW
                )
        ).doesNotThrowAnyException();
    }

    @Test
    void privateRequest_after10Seconds_isAllowed() {

        Instant lastAcceptedAt =
                NOW.minusSeconds(10);

        assertThatCode(() ->
                privatePolicy.validateInterval(
                        lastAcceptedAt,
                        NOW
                )
        ).doesNotThrowAnyException();
    }

    @Test
    void combinedValidation_rejectsInvalidCapacity() {

        assertRejected(HttpStatus.CONFLICT, () ->
                publicPolicy.validate(
                        300_000L,
                        20,
                        1,
                        null,
                        NOW
                )
        );
    }

    private void assertRejected(
            HttpStatus expected,
            ThrowingCallable action
    ) {

        assertThatThrownBy(action)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> {

                    ResponseStatusException exception =
                            (ResponseStatusException) ex;

                    assertThat(exception.getStatusCode())
                            .isEqualTo(expected);
                });
    }
}
