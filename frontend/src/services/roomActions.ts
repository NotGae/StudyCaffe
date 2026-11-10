import { ApiError } from "./api.ts";
import { rooms } from "./studyRooms.ts";
import { sessions } from "./studySessions.ts";
export type RoomActionFeedback = { message: string; link?: string; label?: string };
export function roomSettingsFeedback(error: unknown, roomId: number): RoomActionFeedback {
  if (error instanceof ApiError) {
    if (error.code === "ROOM_NOT_ACTIVE") return roomActionFeedback(error, roomId);
    if (error.status === 400) return { message: "설정을 변경할 수 없습니다. 비밀번호 형식과 현재 공개 범위를 확인한 뒤 다시 시도해 주세요." };
    if (error.status === 403) return { message: "방장만 공개 범위와 비밀번호를 변경할 수 있습니다." };
    if (error.status === 404) return { message: "방 또는 설정 기능을 찾을 수 없습니다. 최신 방 정보를 다시 확인해 주세요." };
    if (error.status >= 500) return { message: "서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요." };
  }
  if (error instanceof TypeError) return { message: "서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요." };
  return roomActionFeedback(error, roomId);
}
export function roomJoinFeedback(error: unknown, privateAttempt: boolean, roomId: number): RoomActionFeedback {
  // The server owns the attempt window; no remaining count or reset time is available.
  if (error instanceof ApiError && error.status === 429) {
    return { message: "너무 많은 가입 시도입니다. 잠시 후 다시 시도해주세요." };
  }
  if ((error instanceof ApiError && error.status >= 500 && error.status < 600) || error instanceof TypeError) {
    return { message: "서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요." };
  }
  // Confirmed StudyRoomService ban denial uses ResponseStatusException with this detail.
  if (error instanceof ApiError && error.status === 403 && error.message === "이 스터디룸에 입장할 수 없습니다.") return { message: "이 스터디룸에 입장할 수 없습니다." };
  // Preserve explicit business policy errors; do not match unverified server detail text.
  if (privateAttempt && error instanceof ApiError && error.status === 403 && !error.code.startsWith("ROOM_")) {
    return { message: "비밀번호를 확인해 주세요. 비밀번호가 맞아도 가입되지 않으면 방 접근 권한을 확인해 주세요." };
  }
  return roomActionFeedback(error, roomId);
}
export function roomActionFeedback(error: unknown, roomId?: number): RoomActionFeedback {
  if (error instanceof ApiError) {
    if (error.status === 401) return { message: "로그인이 필요하거나 세션이 만료되었습니다.", link: "/login?reason=session-expired", label: "다시 로그인" };
    switch (error.code) {
      case "ROOM_ALREADY_IN_ANOTHER_ROOM": return { message: "이미 다른 스터디룸에 소속되어 있습니다. 먼저 기존 방에서 나가주세요. 방장은 방 폐쇄로 소속을 해제해야 합니다.", link: "/", label: "소속 방 및 목록 확인" };
      case "ROOM_ALREADY_JOINED": return { message: "이미 입장한 스터디룸입니다.", link: roomId ? `/study-rooms/${roomId}` : "/study-rooms", label: roomId ? "이 방에서 공부하기" : "방 목록으로" };
      case "ACTIVE_SESSION_EXISTS": return { message: "진행 중인 공부를 종료한 뒤 나갈 수 있습니다. 일시정지도 활성 공부 상태입니다. 확인창을 닫고 방 안의 타이머에서 공부를 종료해 주세요." };
      case "ROOM_OWNER_CANNOT_LEAVE": return { message: "방장은 탈퇴 대신 방을 폐쇄해야 합니다. 다른 회원이 모두 나가고 공부를 종료한 뒤 방 관리에서 폐쇄해 주세요." };
      case "ROOM_HAS_MEMBERS": return { message: "다른 회원이 모두 나간 후 방을 폐쇄할 수 있습니다." };
      case "ROOM_FULL": return { message: "방 정원이 가득 찼습니다. 최신 방 목록에서 다른 방을 확인해 주세요.", link: "/study-rooms", label: "방 목록 새로 조회" };
      case "ROOM_NOT_JOINED": return { message: "이 방에 가입되어 있지 않습니다. 최신 소속 방을 확인해 주세요.", link: "/study-rooms", label: "방 목록으로" };
      case "ROOM_NOT_ACTIVE": return { message: "폐쇄된 스터디룸입니다. 방 목록에서 운영 중인 방을 선택해 주세요.", link: "/study-rooms", label: "방 목록으로" };
      case "ROOM_OWNER_ONLY": return { message: "방장만 방을 수정하거나 폐쇄할 수 있습니다." };
    }
  }
  return { message: error instanceof Error ? error.message : "요청에 실패했습니다. 상태를 확인한 뒤 다시 시도해 주세요." };
}
// This preflight is only a study-state check, never a membership lookup.
// The backend still decides membership/ownership and handles concurrent changes.
export async function exitStudyRoom(roomId: number, action: "leave" | "close"): Promise<void> {
  const active = await sessions.active();
  if (active && (active.status === "STUDYING" || active.status === "PAUSED")) {
    throw new ApiError(409, "ACTIVE_SESSION_EXISTS", "진행 중인 공부를 종료한 뒤 나갈 수 있습니다.");
  }
  if (action === "close") await rooms.close(roomId);
  else await rooms.leave(roomId);
}

