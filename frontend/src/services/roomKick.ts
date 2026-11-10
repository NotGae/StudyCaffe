import { apiFetch, ApiError } from "./api.ts";
import { fetchMyStudyRoom } from "./myStudyRoom.ts";
import { roomActionFeedback } from "./roomActions.ts";

export function canKickMember(myId: string, ownerId: string, targetId: string) {
  return myId === ownerId && targetId !== myId && targetId !== ownerId;
}
export async function kickStudyRoomMember(roomId: number, targetMemberId: string): Promise<void> {
  await apiFetch<void>(`/study-rooms/${roomId}/members/${encodeURIComponent(targetMemberId)}/kick`, { method: "POST" }, 204);
}
export function kickFeedback(error: unknown, roomId: number) {
  if (error instanceof ApiError) {
    if (error.code === "ROOM_OWNER_ONLY") return { message: "방장만 참여자를 강퇴할 수 있습니다." };
    if (error.code === "ROOM_NOT_JOINED") return { message: "이미 이 방을 나간 참여자입니다. 참여자 목록을 새로 확인해 주세요." };
    if (error.status === 400) return { message: "강퇴할 수 없는 대상입니다. 본인과 방장은 강퇴할 수 없습니다." };
    if ([404, 501].includes(error.status)) return { message: "방 또는 강퇴 기능을 찾을 수 없습니다. 최신 상태를 확인해 주세요." };
  }
  return roomActionFeedback(error, roomId);
}
// Only a confirmed membership loss permits navigation; network errors must not imply a kick.
export async function checkRoomMembership(roomId: number, signal?: AbortSignal) {
  const membership = await fetchMyStudyRoom(signal);
  return membership.roomId === roomId;
}
