package com.notgae.backend.studyroom.domain;

public enum StudyRoomQueueFinalStatus {
    COMPLETED,  // 정상 재생 완료
    SKIPPED,    // 방장이 건너뜀
    CANCELLED,
    FAILED      // 재생 불가능
}