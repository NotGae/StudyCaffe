import { apiFetch, ApiError } from "./api.ts";

export interface StudyRoomPresence {
  roomId: number;
  version: number;
  onlineMemberIds: string[];
  onlineCount: number;
}
export type PresenceState = { snapshot: StudyRoomPresence | null; loading: boolean; error: string };

export function parsePresence(value: unknown, roomId: number): StudyRoomPresence {
  if (!value || typeof value !== "object") throw new Error("온라인 상태 응답을 확인하지 못했습니다.");
  const data = value as StudyRoomPresence;
  if (data.roomId !== roomId || !Number.isSafeInteger(data.version) || data.version < 0 ||
    !Array.isArray(data.onlineMemberIds) || data.onlineMemberIds.some(id => typeof id !== "string" || !id.trim()) ||
    new Set(data.onlineMemberIds).size !== data.onlineMemberIds.length || data.onlineCount !== data.onlineMemberIds.length) {
    throw new Error("온라인 상태 응답을 확인하지 못했습니다.");
  }
  return { roomId, version: data.version, onlineMemberIds: [...data.onlineMemberIds], onlineCount: data.onlineCount };
}
export async function getRoomPresence(roomId: number, signal?: AbortSignal): Promise<StudyRoomPresence> {
  if (!Number.isSafeInteger(roomId) || roomId <= 0) throw new Error("스터디룸을 확인해 주세요.");
  return parsePresence(await apiFetch<unknown>(`/study-rooms/${roomId}/presence`, { signal }), roomId);
}

// Each connection gets its own version scope, abort signal and bounded resync timer.
export function createRoomPresence(roomId: number, memberId: string, changed: (state: PresenceState) => void,
  denied: () => void, fetchPresence = getRoomPresence) {
  let state: PresenceState = { snapshot: null, loading: false, error: "" };
  let refreshQueued = false;
  let stopped = false;
  let started = false;
  let resync: ReturnType<typeof setTimeout> | undefined;
  const abort = new AbortController();
  const emit = () => changed({ ...state });
  function apply(next: StudyRoomPresence) {
    // Versions are global to the server: gaps are normal, equal/older snapshots are ignored.
    if (!state.snapshot || next.version > state.snapshot.version) state = { ...state, snapshot: next, error: "" };
  }
  async function refresh() {
    if (stopped || !started) return;
    if (state.loading) { refreshQueued = true; return; }
    state = { ...state, loading: true, error: "" }; emit();
    try {
      const next = await fetchPresence(roomId, abort.signal);
      if (stopped) return;
      apply(parsePresence(next, roomId));
      state = { ...state, loading: false }; emit();
    } catch (error) {
      if (stopped) return;
      const forbidden = error instanceof ApiError && [401, 403].includes(error.status);
      state = { snapshot: forbidden ? null : state.snapshot, loading: false, error: forbidden ? "로그인과 현재 활성 방 소속을 확인해 주세요." :
        error instanceof ApiError && error.status === 404 ? "온라인 정보를 아직 사용할 수 없습니다. 잠시 후 다시 확인해 주세요." : "온라인 상태를 확인하지 못했습니다. 다시 확인해 주세요." };
      if (forbidden) { stopped = true; clearTimeout(resync); abort.abort(); }
      emit();
      if (forbidden) denied();
    } finally {
      if (refreshQueued && !stopped) { refreshQueued = false; void refresh(); }
    }
  }
  return {
    start() {
      if (stopped || started) return;
      started = true;
      // SUBSCRIBE registration can lag the initial GET. Retry once if our subscription is not visible.
      void refresh().then(() => {
        if (stopped) return;
        resync = setTimeout(() => {
          if (!state.snapshot?.onlineMemberIds.includes(memberId)) void refresh();
        }, 1000);
      });
    },
    receive(body: string) {
      if (stopped) return;
      try { apply(parsePresence(JSON.parse(body), roomId)); emit(); }
      catch { state = { ...state, error: "온라인 상태 응답을 확인하지 못했습니다. 다시 확인해 주세요." }; emit(); }
    },
    refresh,
    dispose() {
      if (stopped) return;
      stopped = true; clearTimeout(resync); abort.abort();
      state = { snapshot: null, loading: false, error: "" }; emit();
    },
  };
}

