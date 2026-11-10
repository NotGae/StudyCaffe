import { apiFetch, ApiError } from "./api.ts";

export type RoomStudyState = "IDLE" | "STUDYING" | "PAUSED";
export interface RoomMemberStudyStatus {
  memberId: string;
  sessionId: number | null;
  status: RoomStudyState;
  accumulatedSeconds: number;
  lastResumedAt: string | null;
}
export interface RoomStudyStatusSnapshot {
  roomId: number;
  serverTime: string;
  members: RoomMemberStudyStatus[];
}
export interface RoomStudyStatusChangedEvent {
  roomId: number;
  occurredAt: string;
  member: RoomMemberStudyStatus;
}
export type TimedStudyStatus = { member: RoomMemberStudyStatus; serverTimeMs: number; receivedAt: number };
export type RoomStudyStatusState = {
  members: Map<string, TimedStudyStatus>;
  initialized: boolean;
  loading: boolean;
  error: string;
};
export const emptyRoomStudyStatus = (): RoomStudyStatusState => ({
  members: new Map(), initialized: false, loading: false, error: "",
});
const validDate = (value: unknown): value is string => typeof value === "string" && Number.isFinite(Date.parse(value));
function invalid(): never { throw new Error("공부 상태 응답을 확인하지 못했습니다."); }
function parseMember(value: unknown): RoomMemberStudyStatus {
  if (!value || typeof value !== "object") return invalid();
  const m = value as RoomMemberStudyStatus;
  if (typeof m.memberId !== "string" || !m.memberId.trim() ||
    !Number.isSafeInteger(m.accumulatedSeconds) || m.accumulatedSeconds < 0) return invalid();
  if (m.status === "IDLE") {
    if (m.sessionId !== null || m.accumulatedSeconds !== 0 || m.lastResumedAt !== null) return invalid();
  } else if (m.status === "STUDYING" || m.status === "PAUSED") {
    if (!Number.isSafeInteger(m.sessionId) || m.sessionId! <= 0 ||
      (m.status === "STUDYING" ? !validDate(m.lastResumedAt) : m.lastResumedAt !== null)) return invalid();
  } else return invalid();
  return { memberId: m.memberId, sessionId: m.sessionId, status: m.status,
    accumulatedSeconds: m.accumulatedSeconds, lastResumedAt: m.lastResumedAt };
}
export function parseStudySnapshot(value: unknown, roomId: number): RoomStudyStatusSnapshot {
  if (!value || typeof value !== "object") return invalid();
  const s = value as RoomStudyStatusSnapshot;
  if (s.roomId !== roomId || !validDate(s.serverTime) || !Array.isArray(s.members)) return invalid();
  const members = s.members.map(parseMember);
  if (new Set(members.map(m => m.memberId)).size !== members.length) return invalid();
  return { roomId, serverTime: s.serverTime, members };
}
export function parseStudyEvent(value: unknown, roomId: number): RoomStudyStatusChangedEvent {
  if (!value || typeof value !== "object") return invalid();
  const e = value as RoomStudyStatusChangedEvent;
  if (e.roomId !== roomId || !validDate(e.occurredAt)) return invalid();
  return { roomId, occurredAt: e.occurredAt, member: parseMember(e.member) };
}
export async function getRoomStudyStatus(roomId: number, signal?: AbortSignal) {
  if (!Number.isSafeInteger(roomId) || roomId <= 0) throw new Error("스터디룸을 확인해 주세요.");
  return parseStudySnapshot(await apiFetch<unknown>(`/study-rooms/${roomId}/study-status`, { signal }), roomId);
}
export function displayedStudySeconds(member: RoomMemberStudyStatus, nowMs = Date.now()): number {
  if (member.status === "IDLE") return 0;
  if (member.status === "PAUSED" || !member.lastResumedAt) return member.accumulatedSeconds;
  return member.accumulatedSeconds + Math.max(0, Math.floor((nowMs - Date.parse(member.lastResumedAt)) / 1000));
}
// A monotonic clock avoids client wall-clock skew and catches up after background throttling.
export function timedStudySeconds(value: TimedStudyStatus, now: number) {
  return displayedStudySeconds(value.member, value.serverTimeMs + Math.max(0, now - value.receivedAt));
}

export function createRoomStudyStatus(roomId: number, changed: (state: RoomStudyStatusState) => void,
  denied: () => void, fetchSnapshot = getRoomStudyStatus, now = () => performance.now()) {
  let state = emptyRoomStudyStatus();
  let refreshQueued = false;
  let stopped = false;
  let started = false;
  // Retain only the latest received event per member during a request.
  let buffered = new Map<string, TimedStudyStatus>();
  const abort = new AbortController();
  const emit = () => changed({ ...state });
  async function refresh(force = false) {
    if (stopped || !started) return;
    if (state.loading) { if (force) refreshQueued = true; return; }
    // After initialization, events received before this request are superseded by its snapshot.
    if (state.initialized) buffered = new Map();
    state = { ...state, loading: true, error: "" }; emit();
    try {
      const snapshot = parseStudySnapshot(await fetchSnapshot(roomId, abort.signal), roomId);
      if (stopped) return;
      const receivedAt = now();
      const serverTimeMs = Date.parse(snapshot.serverTime);
      const members = new Map(snapshot.members.map(member => [member.memberId, { member, serverTimeMs, receivedAt }]));
      // The protocol has no revision. Replay in receive order; timestamps are not DB sequence numbers.
      for (const [id, event] of buffered) members.set(id, event);
      buffered = new Map();
      state = { members, initialized: true, loading: false, error: "" }; emit();
    } catch (error) {
      if (stopped) return;
      const forbidden = error instanceof ApiError && [401, 403].includes(error.status);
      state = { ...state, loading: false, error: forbidden ? "로그인과 현재 활성 방 소속을 확인해 주세요." :
        error instanceof ApiError && error.status === 404 ? "공부 상태 정보를 아직 사용할 수 없습니다. 잠시 후 다시 확인해 주세요." :
          "공부 상태를 불러오지 못했습니다. 다시 확인해 주세요." };
      if (forbidden) {
        state.members = new Map(); state.initialized = false;
        stopped = true; buffered.clear(); abort.abort();
      }
      emit();
      if (forbidden) denied();
    } finally {
      if (refreshQueued && !stopped) { refreshQueued = false; void refresh(); }
    }
  }
  return {
    start() { if (!stopped && !started) { started = true; void refresh(); } },
    refresh,
    receive(body: string) {
      if (stopped) return;
      try {
        const event = parseStudyEvent(JSON.parse(body), roomId);
        const value = { member: event.member, serverTimeMs: Date.parse(event.occurredAt), receivedAt: now() };
        if (state.loading || !state.initialized || state.error) buffered.set(event.member.memberId, value);
        if (state.initialized) {
          state = { ...state, members: new Map(state.members).set(event.member.memberId, value) }; emit();
        }
      } catch { state = { ...state, error: "공부 상태 이벤트를 확인하지 못했습니다. 상태를 새로고침해 주세요." }; emit(); }
    },
    dispose() {
      stopped = true; abort.abort(); buffered.clear();
      state = emptyRoomStudyStatus(); emit();
    },
  };
}
