import { apiFetch, ApiError } from "./api.ts";
import { roomActionFeedback } from "./roomActions.ts";
export type BannedMember = { memberId: string; name: string; bannedAt: string };
export type RoomBanList = { roomId: number; members: BannedMember[] };
export function parseRoomBans(value: unknown, roomId: number): RoomBanList {
  const invalid = (): never => { throw new Error("차단 회원 목록 응답을 확인하지 못했습니다."); };
  if (!value || typeof value !== "object") return invalid();
  const data = value as RoomBanList;
  if (data.roomId !== roomId || !Array.isArray(data.members)) return invalid();
  const members = data.members.map(m => {
    if (!m || typeof m.memberId !== "string" || !m.memberId.trim() || typeof m.name !== "string" || !m.name.trim() || typeof m.bannedAt !== "string" || !Number.isFinite(Date.parse(m.bannedAt))) return invalid();
    return { memberId: m.memberId, name: m.name, bannedAt: m.bannedAt };
  });
  if (new Set(members.map(m => m.memberId)).size !== members.length) return invalid();
  return { roomId, members };
}
export const banRoomMember = (roomId: number, memberId: string) => apiFetch<void>(`/study-rooms/${roomId}/bans/${encodeURIComponent(memberId)}`, { method: "POST" }, 204);
export const unbanRoomMember = (roomId: number, memberId: string) => apiFetch<void>(`/study-rooms/${roomId}/bans/${encodeURIComponent(memberId)}`, { method: "DELETE" }, 204);
export async function fetchRoomBans(roomId: number, signal?: AbortSignal) {
  return parseRoomBans(await apiFetch<unknown>(`/study-rooms/${roomId}/bans`, { signal }, 200), roomId);
}
export function banFeedback(error: unknown, roomId: number, action: "ban" | "unban" | "list") {
  if (error instanceof ApiError) {
    if (error.status === 401 || error.code === "ROOM_NOT_ACTIVE") return roomActionFeedback(error, roomId);
    if (error.code === "ROOM_OWNER_ONLY" || error.status === 403) return { message: "방장만 차단 회원을 관리할 수 있습니다." };
    if (error.status === 400) return { message: "차단할 수 없는 대상입니다. 본인과 방장은 차단할 수 없습니다." };
    if (error.status === 409 && action === "ban") return { message: "이미 차단되었거나 상태가 변경된 회원입니다. 차단 회원 목록을 새로 확인해 주세요." };
    if (error.status === 404) return { message: action === "unban" ? "차단 기록 또는 대상을 찾을 수 없습니다. 목록을 새로 확인해 주세요." : "방 또는 차단 기능을 찾을 수 없습니다." };
  }
  return roomActionFeedback(error, roomId);
}
export type BanListState = { members: BannedMember[]; loading: boolean; error: string };
// Latest request wins; disposal clears private data and ignores late responses.
export function createRoomBanList(roomId: number, changed: (state: BanListState) => void, fetchList = fetchRoomBans) {
  let stopped = false, version = 0;
  let abort: AbortController | undefined;
  return {
    async refresh() {
      if (stopped) return;
      const current = ++version;
      abort?.abort(); abort = new AbortController();
      changed({ members: [], loading: true, error: "" });
      try {
        const result = await fetchList(roomId, abort.signal);
        if (!stopped && current === version) changed({ members: result.members, loading: false, error: "" });
      } catch (error) {
        if (!stopped && current === version) changed({ members: [], loading: false, error: banFeedback(error, roomId, "list").message });
      }
    },
    dispose() { stopped = true; ++version; abort?.abort(); },
  };
}
