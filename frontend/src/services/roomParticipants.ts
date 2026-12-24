import { apiFetch, ApiError } from "./api.ts";
export type MemberProfile = { memberId: string; name: string; profileImage: string | null; guest?: boolean };
export type MemberRoster = { roomId: number; members: MemberProfile[] };
export type RosterState = { members: Map<string, MemberProfile>; initialized: boolean; loading: boolean; error: string };
export const emptyRoster = (): RosterState => ({ members: new Map(), initialized: false, loading: false, error: "" });
export function parseRoster(value: unknown, roomId: number): MemberRoster {
  const invalid = () => { throw new Error("참여자 정보 응답을 확인하지 못했습니다."); };
  if (!value || typeof value !== "object") return invalid();
  const data = value as MemberRoster;
  if (data.roomId !== roomId || !Array.isArray(data.members) || data.members.length > 50) return invalid();
  const members = data.members.map(member => {
    if (!member || typeof member.memberId !== "string" || !member.memberId.trim() || typeof member.name !== "string" || !member.name.trim() ||
      (member.profileImage !== null && typeof member.profileImage !== "string")) return invalid();
    return { memberId: member.memberId, name: member.name, profileImage: member.profileImage, ...(member.guest === true ? { guest: true } : {}) };
  });
  if (new Set(members.map(m => m.memberId)).size !== members.length) return invalid();
  return { roomId, members };
}
export async function getRoomMembers(roomId: number, signal?: AbortSignal) {
  if (!Number.isSafeInteger(roomId) || roomId <= 0) throw new Error("스터디룸을 확인해 주세요.");
  return parseRoster(await apiFetch<unknown>(`/study-rooms/${roomId}/members`, { signal }, 200), roomId);
}
export function onlineParticipants(ids: string[], roster: Map<string, MemberProfile>, myId: string, ownerId: string) {
  return [...new Set(ids)].map(memberId => ({ memberId, profile: roster.get(memberId), isMe: memberId === myId, isOwner: memberId === ownerId }))
    .sort((a, b) => Number(b.isMe) - Number(a.isMe) || Number(b.isOwner) - Number(a.isOwner) ||
      (a.profile?.name ?? "").localeCompare(b.profile?.name ?? "", "ko") || a.memberId.localeCompare(b.memberId));
}
// One roster per room connection. Unknown IDs get one bounded resync, never a polling loop.
export function createRoomRoster(roomId: number, changed: (state: RosterState) => void, denied: () => void, fetchRoster = getRoomMembers) {
  let state = emptyRoster();
  let refreshQueued = false;
  let stopped = false, started = false, unavailable = false;
  let onlineIds: string[] = [];
  const checked = new Set<string>();
  const abort = new AbortController();
  let resync: ReturnType<typeof setTimeout> | undefined;
  const emit = () => changed({ ...state });
  function ensure() {
    if (!started || stopped || unavailable || state.loading || state.error) return;
    const unknown = onlineIds.filter(id => !state.members.has(id) && !checked.has(id));
    if (unknown.length && resync === undefined) {
      resync = setTimeout(() => {
        resync = undefined;
        const missing = onlineIds.filter(id => !state.members.has(id) && !checked.has(id));
        if (!missing.length || stopped || unavailable) return;
        missing.forEach(id => checked.add(id)); void refresh();
      }, 150);
    }
  }
  async function refresh() {
    if (!started || stopped || unavailable) return;
    if (state.loading) { refreshQueued = true; return; }
    clearTimeout(resync); resync = undefined;
    state = { ...state, loading: true, error: "" }; emit();
    try {
      const data = parseRoster(await fetchRoster(roomId, abort.signal), roomId);
      if (stopped) return;
      state = { members: new Map(data.members.map(m => [m.memberId, m])), initialized: true, loading: false, error: "" }; emit(); ensure();
    } catch (error) {
      if (stopped) return;
      const forbidden = error instanceof ApiError && ([401, 403].includes(error.status) || ["ROOM_NOT_JOINED", "ROOM_NOT_ACTIVE"].includes(error.code));
      unavailable = error instanceof ApiError && [404, 501].includes(error.status);
      state = { ...state, loading: false, error: forbidden ? "로그인과 활성 방 소속을 확인해 주세요." : unavailable ? "참여자 정보 기능이 아직 준비되지 않았습니다. 정보를 확인할 수 있는 회원만 이름을 표시합니다." : "참여자 정보를 불러오지 못했습니다. 상태 새로고침으로 다시 확인해 주세요." };
      if (forbidden) { state.members = new Map(); stopped = true; abort.abort(); }
      emit(); if (forbidden) denied();
    } finally {
      if (refreshQueued && !stopped) { refreshQueued = false; void refresh(); }
    }
  }
  return {
    start() { if (!started && !stopped) { started = true; void refresh(); } },
    online(ids: string[]) { onlineIds = ids; ensure(); },
    refresh,
    dispose() { stopped = true; clearTimeout(resync); abort.abort(); checked.clear(); onlineIds = []; state = emptyRoster(); emit(); },
  };
}
