package com.notgae.backend.studyroom.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 재생목록 스케줄러의 안전한 실행 조건을 검증한다.
 *
 * 자동 완료 스케줄러를 활성화할 경우
 * 서버 재시작 복구 기능도 반드시 활성화해야 한다.
 */
@Component
public class StudyRoomPlaylistStartupGuard {

    public StudyRoomPlaylistStartupGuard(
            @Value("${notgae.playlist.completion.enabled:false}")
            boolean completionEnabled,

            @Value("${notgae.playlist.recovery.enabled:false}")
            boolean recoveryEnabled
    ) {
        if (completionEnabled && !recoveryEnabled) {
            throw new IllegalStateException(
                    "자동 완료 스케줄러가 활성화되어 있으면 "
                            + "서버 재시작 복구도 활성화해야 합니다. "
                            + "PLAYLIST_STARTUP_RECOVERY_ENABLED=true "
                            + "설정을 확인하세요."
            );
        }
    }
}