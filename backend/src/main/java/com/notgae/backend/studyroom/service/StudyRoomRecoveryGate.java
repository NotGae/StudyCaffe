package com.notgae.backend.studyroom.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class StudyRoomRecoveryGate {

    private final AtomicBoolean ready;

    public StudyRoomRecoveryGate(
            @Value("${notgae.playlist.recovery.enabled:false}")
            boolean recoveryEnabled
    ) {
        // 복구 기능이 꺼져 있다면
        // 기존 API 동작에 영향을 주지 않는다.
        this.ready = new AtomicBoolean(!recoveryEnabled);
    }

    public boolean isReady() {
        return ready.get();
    }

    public void markCompleted() {
        ready.set(true);
    }
}