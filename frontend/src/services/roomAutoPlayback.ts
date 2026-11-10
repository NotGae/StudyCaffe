import { apiFetch, ApiError } from "./api.ts";
import type { PlaybackStatus } from "./roomPlayback.ts";

export type AutoPlaybackStopReason = "NONE" | "MANUAL" | "OWNER_OFFLINE";
export type AutoPlaybackAction = "start" | "stop" | "skip";
export type AutoPlaybackSnapshot = {
  roomId: number;
  autoPlaybackEnabled: boolean;
  stopReason: AutoPlaybackStopReason;
  status: PlaybackStatus;
  playbackItemId: number | null;
  videoId: string | null;
  currentPositionMs: number;
  revision: number;
  autoPlaybackRevision: number;
  serverTime: string;
};
export type AutoPlaybackState = {
  snapshot: AutoPlaybackSnapshot | null;
  loading: boolean;
  pendingCommand: boolean;
  error: string;
  commandError: string;
};
export const emptyAutoPlayback = (): AutoPlaybackState => ({
  snapshot: null, loading: false, pendingCommand: false, error: "", commandError: "",
});
const nonnegative = (v: unknown): v is number => Number.isSafeInteger(v) && (v as number) >= 0;
const positive = (v: unknown): v is number => Number.isSafeInteger(v) && (v as number) > 0;
const instant = (v: unknown): v is string => {
  if (typeof v !== "string") return false;
  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):(\d{2})(?:\.\d+)?(?:Z|([+-])(\d{2}):(\d{2}))$/.exec(v);
  if (!match || !Number.isFinite(Date.parse(v))) return false;
  const [, year, month, day, hour, minute, second, , offsetHours, offsetMinutes] = match;
  const y = Number(year), m = Number(month), d = Number(day);
  return m >= 1 && m <= 12 && d >= 1 && d <= new Date(Date.UTC(y, m, 0)).getUTCDate() &&
    Number(hour) < 24 && Number(minute) < 60 && Number(second) < 60 &&
    (offsetHours === undefined || (Number(offsetHours) <= 23 && Number(offsetMinutes) < 60));
};
const youtubeId = (v: unknown): v is string => typeof v === "string" && /^[A-Za-z0-9_-]{11}$/.test(v);
function invalid(): never { throw new Error("자동재생 상태 응답을 확인하지 못했습니다."); }

export function parseAutoPlayback(value: unknown, roomId: number): AutoPlaybackSnapshot {
  if (!positive(roomId) || !value || typeof value !== "object") return invalid();
  const v = value as Record<string, unknown>;
  if (v.roomId !== roomId || typeof v.autoPlaybackEnabled !== "boolean" ||
    !["NONE", "MANUAL", "OWNER_OFFLINE"].includes(v.stopReason as string) ||
    !["STOPPED", "PLAYING", "PAUSED"].includes(v.status as string) ||
    !nonnegative(v.currentPositionMs) || !nonnegative(v.revision) ||
    !nonnegative(v.autoPlaybackRevision) || !instant(v.serverTime) ||
    (v.playbackItemId !== null && !positive(v.playbackItemId)) ||
    (v.videoId !== null && !youtubeId(v.videoId))) return invalid();
  if (v.status === "STOPPED" && (v.videoId !== null || v.playbackItemId !== null || v.currentPositionMs !== 0)) return invalid();
  if (v.status !== "STOPPED" && v.videoId === null) return invalid();
  if (v.playbackItemId !== null && v.videoId === null) return invalid();
  return {
    roomId, autoPlaybackEnabled: v.autoPlaybackEnabled as boolean,
    stopReason: v.stopReason as AutoPlaybackStopReason,
    status: v.status as PlaybackStatus,
    playbackItemId: v.playbackItemId as number | null,
    videoId: v.videoId as string | null,
    currentPositionMs: v.currentPositionMs as number,
    revision: v.revision as number,
    autoPlaybackRevision: v.autoPlaybackRevision as number,
    serverTime: v.serverTime as string,
  };
}
function root(roomId: number) {
  if (!positive(roomId)) throw new Error("스터디룸을 확인해 주세요.");
  return `/study-rooms/${roomId}/auto-playback`;
}
export async function getAutoPlayback(roomId: number, signal?: AbortSignal) {
  return parseAutoPlayback(await apiFetch<unknown>(root(roomId), { signal }, 200), roomId);
}
export async function changeAutoPlayback(roomId: number, action: AutoPlaybackAction,
  revision: number, autoPlaybackRevision: number, signal?: AbortSignal) {
  if (!["start", "stop", "skip"].includes(action)) throw new Error("자동재생 명령을 확인해 주세요.");
  if (!nonnegative(revision) || !nonnegative(autoPlaybackRevision)) {
    throw new Error("최신 자동재생 상태를 확인한 뒤 다시 시도해 주세요.");
  }
  return parseAutoPlayback(await apiFetch<unknown>(`${root(roomId)}/${action}`, {
    method: "POST", headers: {
      "X-Playback-Revision": String(revision),
      "X-Auto-Playback-Revision": String(autoPlaybackRevision),
    }, signal,
  }, 200), roomId);
}
export function autoPlaybackFeedback(error: unknown) {
  if (error instanceof ApiError) {
    if (error.status === 401) return "로그인이 만료되었습니다. 다시 로그인해 주세요.";
    if (error.status === 403) return "방장 온라인 상태, 방 소속 및 권한을 확인해 주세요.";
    if (error.status === 404) return "스터디룸 또는 영상을 찾지 못했습니다. 최신 상태를 조회해 주세요.";
    if (error.status === 409) return "재생 상태나 revision이 변경되었습니다. 최신 상태를 확인하고 다시 시도해 주세요.";
    if (error.status === 400 || error.status === 422) return "요청 정보를 확인해 주세요.";
    if (error.status === 429) return "요청이 너무 많습니다. 잠시 후 다시 시도해 주세요.";
  }
  return "자동재생 상태를 확인하지 못했습니다. 다시 조작하기 전에 새로고침해 주세요.";
}

// One controller per STOMP connection. Events invalidate server state; they never provide a snapshot.
export function createRoomAutoPlayback(roomId: number,
  changed: (state: AutoPlaybackState) => void, denied: () => void,
  fetchSnapshot = getAutoPlayback, sendCommand = changeAutoPlayback) {
  let state = emptyAutoPlayback();
  let stopped = false, started = false, pendingRefresh = false;
  const abort = new AbortController();
  const emit = () => changed({ ...state });
  function apply(value: unknown) {
    if (stopped) return;
    const next = parseAutoPlayback(value, roomId);
    const prev = state.snapshot;
    // Both server revisions are monotone. Do not rewind either dimension.
    if (prev && (next.revision < prev.revision ||
      next.autoPlaybackRevision < prev.autoPlaybackRevision ||
      (next.revision === prev.revision && next.autoPlaybackRevision === prev.autoPlaybackRevision &&
       Date.parse(next.serverTime) < Date.parse(prev.serverTime)))) return;
    state = { ...state, snapshot: next, error: "" }; emit();
  }
  async function refresh() {
    if (stopped || !started) return;
    if (state.loading) { pendingRefresh = true; return; }
    state = { ...state, loading: true }; emit();
    try {
      const value = await fetchSnapshot(roomId, abort.signal);
      if (stopped) return;
      apply(value);
      state = { ...state, loading: false }; emit();
    } catch (error) {
      if (stopped) return;
      const forbidden = error instanceof ApiError && [401, 403].includes(error.status);
      state = { ...state, snapshot: forbidden ? null : state.snapshot, loading: false, error: autoPlaybackFeedback(error) }; emit();
      if (forbidden) { stopped = true; abort.abort(); denied(); }
    } finally {
      if (pendingRefresh && !stopped) { pendingRefresh = false; void refresh(); }
    }
  }
  async function execute(action: AutoPlaybackAction) {
    if (stopped || !started || state.pendingCommand || state.loading || !state.snapshot || state.error) {
      throw new Error("최신 자동재생 상태를 확인한 뒤 다시 시도해 주세요.");
    }
    const { revision, autoPlaybackRevision } = state.snapshot;
    state = { ...state, pendingCommand: true, commandError: "" }; emit();
    try {
      const value = await sendCommand(roomId, action, revision, autoPlaybackRevision, abort.signal);
      if (!stopped) apply(value);
      return value;
    } catch (error) {
      if (!stopped) {
        state = { ...state, commandError: autoPlaybackFeedback(error) }; emit();
        // 409 is not retried. Reload state so a later, explicitly requested command has fresh revisions.
        if (error instanceof ApiError && error.status === 409) void refresh();
      }
      throw error;
    } finally {
      if (!stopped) { state = { ...state, pendingCommand: false }; emit(); }
    }
  }
  return {
    start() { if (!started && !stopped) { started = true; void refresh(); } },
    refresh, apply, execute,
    receive(body: string) {
      if (stopped) return;
      try {
        const event = JSON.parse(body);
        if (event && event.roomId === roomId && event.type === "AUTO_PLAYBACK_SETTINGS_CHANGED") void refresh();
      } catch { /* Malformed notifications must not close the shared STOMP connection. */ }
    },
    dispose() { stopped = true; pendingRefresh = false; abort.abort(); state = emptyAutoPlayback(); emit(); },
  };
}
