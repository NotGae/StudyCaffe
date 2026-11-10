import { apiFetch, ApiError } from "./api.ts";
import { beginPlaybackRequest, recordPlaybackResponse, clockForSnapshot } from "./playbackClock.ts";
import type { PlaybackClock } from "./playbackClock.ts";
export type PlaybackStatus = "STOPPED" | "PLAYING" | "PAUSED";
export type PlaybackSnapshot = { roomId: number; status: PlaybackStatus; videoId: string | null; basePositionMs: number; anchorAt: string | null; currentPositionMs: number; revision: number; serverTime: string };
export type PlaybackState = { snapshot: PlaybackSnapshot | null; clock: PlaybackClock | null; loading: boolean; error: string };
export type PlaybackCommand = { action: "play"; itemId: number; positionMs: number } | { action: "seek"; positionMs: number } | { action: "pause" | "resume" | "stop" };
export const emptyPlayback = (): PlaybackState => ({ snapshot: null, clock: null, loading: false, error: "" });
const nonnegative = (v: number) => Number.isSafeInteger(v) && v >= 0;
const date = (v: unknown): v is string => typeof v === "string" && Number.isFinite(Date.parse(v));
export function parsePlayback(value: unknown, roomId: number): PlaybackSnapshot {
  const invalid = (): never => { throw new Error("재생 상태 응답을 확인하지 못했습니다."); };
  if (!value || typeof value !== "object") return invalid();
  const s = value as PlaybackSnapshot;
  if (s.roomId !== roomId || !nonnegative(s.revision) || !nonnegative(s.basePositionMs) || !nonnegative(s.currentPositionMs) || !date(s.serverTime)) return invalid();
  if (s.status === "STOPPED") {
    if (s.videoId !== null || s.anchorAt !== null || s.basePositionMs !== 0 || s.currentPositionMs !== 0) return invalid();
  } else if (s.status === "PLAYING" || s.status === "PAUSED") {
    if (typeof s.videoId !== "string" || !/^[A-Za-z0-9_-]{11}$/.test(s.videoId)) return invalid();
    if (s.status === "PLAYING" ? !date(s.anchorAt) : s.anchorAt !== null || s.currentPositionMs !== s.basePositionMs) return invalid();
  } else return invalid();
  return { roomId, status: s.status, videoId: s.videoId, basePositionMs: s.basePositionMs, anchorAt: s.anchorAt, currentPositionMs: s.currentPositionMs, revision: s.revision, serverTime: s.serverTime };
}
function root(roomId: number) {
  if (!Number.isSafeInteger(roomId) || roomId <= 0) throw new Error("스터디룸을 확인해 주세요.");
  return `/study-rooms/${roomId}/playback`;
}
export async function getPlayback(roomId: number, signal?: AbortSignal) {
  const request = beginPlaybackRequest();
  return recordPlaybackResponse(parsePlayback(await apiFetch<unknown>(root(roomId), { signal }, 200), roomId), request);
}
export async function changePlayback(roomId: number, command: PlaybackCommand, revision: number, signal?: AbortSignal) {
  if (!nonnegative(revision)) throw new Error("최신 재생 상태를 확인한 뒤 다시 조작해 주세요.");
  let body: string | undefined;
  if (command.action === "play" || command.action === "seek") {
    if (!nonnegative(command.positionMs)) throw new Error("위치는 0 이상의 안전한 정수여야 합니다.");
    if (command.action === "play") {
      if (!Number.isSafeInteger(command.itemId) || command.itemId <= 0) throw new Error("재생목록 항목을 선택해 주세요.");
      body = JSON.stringify({ itemId: command.itemId, positionMs: command.positionMs });
    } else body = JSON.stringify({ positionMs: command.positionMs });
  } else if (!["pause", "resume", "stop"].includes(command.action)) throw new Error("재생 명령을 확인해 주세요.");
  const request = beginPlaybackRequest();
  return recordPlaybackResponse(parsePlayback(await apiFetch<unknown>(`${root(roomId)}/${command.action}`, { method: "POST", headers: { "X-Playback-Revision": String(revision) }, body, signal }, 200), roomId), request);
}
export function playbackFeedback(error: unknown) {
  if (error instanceof ApiError) {
    if (error.status === 401) return "로그인이 만료되었습니다. 다시 로그인해 주세요.";
    if (error.status === 403) return "재생 상태를 변경할 권한이 없습니다. 방장 여부, 방 소속과 같이보기 ON 여부를 확인해 주세요.";
    if (error.status === 400) return "영상 항목과 위치를 확인해 주세요. 위치는 0 이상이어야 합니다.";
    if (error.status === 404) return "방 또는 영상 항목을 찾을 수 없습니다. 최신 목록을 확인해 주세요.";
    if (error.status === 409) return "재생 상태가 변경되어 요청을 처리할 수 없습니다. 최신 상태를 확인하고 다시 시도해 주세요.";
  }
  return "재생 상태를 확인하지 못했습니다. 다시 조작하기 전에 상태를 새로고침해 주세요.";
}
export function playbackPositionInput(seconds: string) {
  if (!/^\d+(?:\.\d{1,3})?$/.test(seconds)) throw new Error("위치는 0 이상의 초 단위 숫자로 입력해 주세요 (소수점 3자리까지).");
  const ms = Math.round(Number(seconds) * 1000);
  if (!nonnegative(ms)) throw new Error("입력한 위치가 너무 큽니다.");
  return ms;
}
export function playbackPositionText(ms: number) {
  const seconds = Math.floor(ms / 1000);
  return `${Math.floor(seconds / 3600).toString().padStart(2, "0")}:${Math.floor(seconds / 60 % 60).toString().padStart(2, "0")}:${(seconds % 60).toString().padStart(2, "0")}`;
}
// Same connection-scoped pending/abort lifecycle as the existing playlist controller.
export function createRoomPlayback(roomId: number, changed: (state: PlaybackState) => void, denied: () => void, fetchSnapshot = getPlayback) {
  let state = emptyPlayback();
  let stopped = false, started = false, pending = false;
  let observedRevision = -1;
  const abort = new AbortController();
  const emit = () => changed({ ...state });
  function apply(value: unknown) {
    if (stopped) return;
    const next = parsePlayback(value, roomId);
    const clock = clockForSnapshot(value as object, next);
    const previous = state.snapshot;
    if (previous && (next.revision < previous.revision || (next.revision === previous.revision && Date.parse(next.serverTime) < Date.parse(previous.serverTime)))) return;
    if (previous && next.revision === previous.revision && next.serverTime === previous.serverTime && clock.generation < (state.clock?.generation ?? 0)) return;
    state = { ...state, snapshot: next, clock, error: next.revision < observedRevision ? "최신 재생 상태를 아직 확인하지 못했습니다. 상태를 새로고침해 주세요." : "" };
    emit();
  }
  async function refresh() {
    if (stopped || !started) return;
    if (state.loading) { pending = true; return; }
    state = { ...state, loading: true }; emit();
    try {
      const snapshot = await fetchSnapshot(roomId, abort.signal);
      if (stopped) return;
      apply(snapshot); state = { ...state, loading: false }; emit();
    } catch (error) {
      if (stopped) return;
      const forbidden = error instanceof ApiError && [401, 403].includes(error.status);
      state = { snapshot: forbidden ? null : state.snapshot, clock: forbidden ? null : state.clock, loading: false, error: playbackFeedback(error) }; emit();
      if (forbidden) { stopped = true; abort.abort(); denied(); }
    } finally {
      if (pending && !stopped) { pending = false; void refresh(); }
    }
  }
  return {
    start() { if (!started && !stopped) { started = true; void refresh(); } },
    refresh, apply,
    receive(body: string) {
      if (stopped) return;
      try {
        const event = JSON.parse(body);
        if (!event || event.roomId !== roomId || event.type !== "PLAYBACK_CHANGED" || !nonnegative(event.revision)) return;
        observedRevision = Math.max(observedRevision, event.revision);
        if (!state.snapshot || state.error || event.revision > state.snapshot.revision) void refresh();
      } catch { /* A malformed event must not close the shared STOMP connection. */ }
    },
    dispose() { stopped = true; pending = false; abort.abort(); state = emptyPlayback(); emit(); },
  };
}
