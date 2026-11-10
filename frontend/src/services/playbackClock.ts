import type { PlaybackSnapshot } from "./roomPlayback.ts";

export type PlaybackClock = { snapshot: PlaybackSnapshot; receivedMonoMs: number; estimatedOneWayMs: number; generation: number };
const timings = new WeakMap<object, PlaybackClock>();
let generation = 0;
export const beginPlaybackRequest = () => ({ start: performance.now(), generation: ++generation });
export function makePlaybackClock(snapshot: PlaybackSnapshot, start: number, received: number, generation = 0): PlaybackClock {
  return { snapshot, receivedMonoMs: received, estimatedOneWayMs: Math.min(Math.max(0, received - start) / 2, 750), generation };
}
export function recordPlaybackResponse(snapshot: PlaybackSnapshot, request: ReturnType<typeof beginPlaybackRequest>) {
  timings.set(snapshot, makePlaybackClock(snapshot, request.start, performance.now(), request.generation));
  return snapshot;
}
export function clockForSnapshot(value: object, snapshot: PlaybackSnapshot): PlaybackClock {
  const timing = timings.get(value);
  return timing ? { ...timing, snapshot } : makePlaybackClock(snapshot, performance.now(), performance.now());
}
export function targetPositionMs(clock: PlaybackClock, nowMonoMs: number) {
  const s = clock.snapshot;
  if (s.status === "STOPPED") return 0;
  if (s.status === "PAUSED") return Math.max(0, s.currentPositionMs);
  return Math.max(0, s.currentPositionMs + clock.estimatedOneWayMs + Math.max(0, nowMonoMs - clock.receivedMonoMs));
}
