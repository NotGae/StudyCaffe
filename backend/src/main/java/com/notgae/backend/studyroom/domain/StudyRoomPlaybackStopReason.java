package com.notgae.backend.studyroom.domain;

public enum StudyRoomPlaybackStopReason {
    NONE,           // 중지 사유 없음
    MANUAL,         // 방장이 수동으로 중지
    OWNER_OFFLINE   // 방장 연결 종료로 자동 중지
}