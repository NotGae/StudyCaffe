package com.notgae.backend.studyroom.service;

import com.notgae.backend.studyroom.watch.service.StudyRoomPlaylistStartupGuard;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class StudyRoomPlaylistStartupGuardTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner()
                    .withUserConfiguration(
                            StudyRoomPlaylistStartupGuard.class
                    );

    @Test
    void completionEnabled_withoutRecovery_failsStartup() {

        contextRunner.withPropertyValues(
                "notgae.playlist.completion.enabled=true",
                "notgae.playlist.recovery.enabled=false"
        ).run(context -> {

            assertThat(context.getStartupFailure())
                    .isNotNull()
                    .hasRootCauseInstanceOf(
                            IllegalStateException.class
                    )
                    .hasStackTraceContaining(
                            "PLAYLIST_STARTUP_RECOVERY_ENABLED=true"
                    );
        });
    }

    @ParameterizedTest
    @CsvSource({
            "false, false",
            "false, true",
            "true, true"
    })
    void validConfigurations_startSuccessfully(
            boolean completionEnabled,
            boolean recoveryEnabled
    ) {

        contextRunner.withPropertyValues(
                "notgae.playlist.completion.enabled="
                        + completionEnabled,
                "notgae.playlist.recovery.enabled="
                        + recoveryEnabled
        ).run(context -> {

            assertThat(context.getStartupFailure())
                    .isNull();

            assertThat(context)
                    .hasSingleBean(
                            StudyRoomPlaylistStartupGuard.class
                    );
        });
    }

    @Test
    void missingProperties_useSafeDefaults() {

        contextRunner.run(context -> {

            assertThat(context.getStartupFailure())
                    .isNull();

            assertThat(context)
                    .hasSingleBean(
                            StudyRoomPlaylistStartupGuard.class
                    );
        });
    }
}