package com.notgae.backend.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "회원을 찾을 수 없습니다."),

    ROOM_NOT_FOUND(HttpStatus.NOT_FOUND, "스터디룸을 찾을 수 없습니다."),
    ROOM_NOT_ACTIVE(HttpStatus.CONFLICT, "운영 중인 스터디룸이 아닙니다."),
    ROOM_ALREADY_JOINED(HttpStatus.CONFLICT, "이미 가입한 스터디룸입니다."),
    ROOM_ALREADY_IN_ANOTHER_ROOM(HttpStatus.CONFLICT, "이미 다른 스터디룸에 소속되어 있습니다."),
    ROOM_NOT_JOINED(HttpStatus.CONFLICT, "가입하지 않은 스터디룸입니다."),
    ROOM_FULL(HttpStatus.CONFLICT, "스터디룸 정원이 초과되었습니다."),
    ROOM_GUEST_NOT_ALLOWED(HttpStatus.FORBIDDEN, "게스트 입장이 허용되지 않은 스터디룸입니다."),
    ROOM_OWNER_ONLY(HttpStatus.FORBIDDEN, "스터디룸 방장만 수행할 수 있습니다."),
    ROOM_OWNER_CANNOT_LEAVE(HttpStatus.CONFLICT, "방장은 스터디룸을 탈퇴할 수 없습니다."),
    ROOM_HAS_MEMBERS(HttpStatus.CONFLICT, "다른 가입자가 남아 있어 폐쇄할 수 없습니다."),
    ACTIVE_SESSION_EXISTS(HttpStatus.CONFLICT, "공부 세션을 종료한 후 진행할 수 있습니다."),
    SESSION_NOT_FOUND(HttpStatus.NOT_FOUND,"공부 세션을 찾을 수 없습니다."),
    SESSION_ALREADY_ACTIVE(HttpStatus.CONFLICT, "이미 진행 중인 공부 세션이 있습니다."),
    SESSION_INVALID_STATE(HttpStatus.CONFLICT, "현재 공부 세션 상태에서는 실행할 수 없습니다."),
    SESSION_ACCESS_DENIED(HttpStatus.FORBIDDEN, "본인의 공부 세션만 조작할 수 있습니다."),
    SESSION_CONCURRENT_MODIFICATION(HttpStatus.CONFLICT, "다른 요청으로 공부 세션 상태가 변경되었습니다. 최신 상태를 다시 조회해주세요.");

    private final HttpStatus status;
    private final String message;
}