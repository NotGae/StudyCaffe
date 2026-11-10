import type { AutoPlaybackSnapshot } from "./roomAutoPlayback.ts";

/**
 * Client-only affordances. The backend still authorizes the owner, online STOMP
 * presence, the item state and BOTH optimistic revisions on every POST.
 */
export type AutoPlaybackControlsInput = {
  owner: boolean;
  connected: boolean;
  watchEnabled: boolean;
  busy: boolean;
  snapshot: AutoPlaybackSnapshot | null;
  /** A newer /playback snapshot means the /auto-playback revision may be stale. */
  latestPlaybackRevision: number | null;
};

export type AutoPlaybackControls = {
  start: boolean;
  stop: boolean;
  skip: boolean;
  reason: string;
};

// Manual controls use /playback's revision, so both snapshots must describe
// the same playback state before treating a video as outside the FIFO queue.
export function manualPlaybackAllowed(snapshot: AutoPlaybackSnapshot | null, latestPlaybackRevision: number | null): boolean {
  return !!snapshot && latestPlaybackRevision === snapshot.revision &&
    !snapshot.autoPlaybackEnabled && snapshot.playbackItemId === null &&
    snapshot.status !== "STOPPED";
}

export function autoPlaybackControls(input: AutoPlaybackControlsInput): AutoPlaybackControls {
  const disabled = (reason: string): AutoPlaybackControls => ({ start: false, stop: false, skip: false, reason });
  if (!input.owner) return disabled("자동재생 제어는 방장만 할 수 있습니다.");
  if (!input.connected) return disabled("서버 연결 후 방장이 자동재생을 제어할 수 있습니다.");
  if (!input.snapshot || input.busy) return disabled("최신 자동재생 상태를 확인한 뒤 조작할 수 있습니다.");
  if (!input.watchEnabled) return disabled("같이보기를 켜면 자동재생을 시작할 수 있습니다.");
  const snapshot = input.snapshot;
  if (input.latestPlaybackRevision !== null && input.latestPlaybackRevision > snapshot.revision) {
    return disabled("재생 상태가 갱신되었습니다. 자동재생 상태를 새로고침해 주세요.");
  }

  const managedCurrent = snapshot.playbackItemId !== null && snapshot.status !== "STOPPED";
  const manualActive = snapshot.playbackItemId === null && snapshot.status !== "STOPPED";
  // START must not replace an unrelated manual playing/paused session.
  const start = !manualActive && (!snapshot.autoPlaybackEnabled ||
    (snapshot.status === "PAUSED" && managedCurrent));
  // STOP is also meaningful while auto mode is ON but the queue is empty.
  const stop = snapshot.autoPlaybackEnabled;
  // Server skipCurrent validates PLAYING queueStatus and matching playback item.
  // A stopped/owner-offline paused queue item can still be skipped by its online owner.
  const skip = managedCurrent;
  return {
    start, stop, skip,
    reason: manualActive ? "현재 수동 재생 영상이 있어 자동 대기열을 시작할 수 없습니다." : "",
  };
}
