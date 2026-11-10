import { targetPositionMs } from "./playbackClock.ts";
import type { PlaybackClock } from "./playbackClock.ts";

export interface YouTubePlayer {
  loadVideoById(options: { videoId: string; startSeconds: number }): void;
  cueVideoById(options: { videoId: string; startSeconds: number }): void;
  playVideo(): void; pauseVideo(): void; stopVideo(): void;
  seekTo(seconds: number, allowSeekAhead: boolean): void;
  getCurrentTime(): number; getDuration(): number; getPlayerState(): number;
  setVolume(volume: number): void; mute(): void; unMute(): void; destroy(): void;
}
type PlayerEvent = { target: YouTubePlayer; data: number };
export type YouTubeAPI = { Player: new (element: HTMLElement, options: {
  width: string; height: string; playerVars: Record<string, string | number>;
  events: { onReady: (event: PlayerEvent) => void; onStateChange: (event: PlayerEvent) => void; onError: (event: PlayerEvent) => void; onAutoplayBlocked: () => void };
}) => YouTubePlayer };
declare global { interface Window { YT?: YouTubeAPI; onYouTubeIframeAPIReady?: () => void } }
let apiPromise: Promise<YouTubeAPI> | undefined;
export function loadYouTubeAPI(): Promise<YouTubeAPI> {
  if (window.YT?.Player) return Promise.resolve(window.YT);
  if (apiPromise) return apiPromise;
  apiPromise = new Promise<YouTubeAPI>((resolve, reject) => {
    const previous = window.onYouTubeIframeAPIReady;
    let script = document.querySelector<HTMLScriptElement>('script[src="https://www.youtube.com/iframe_api"]');
    const owned = !script;
    if (!script) { script = document.createElement("script"); script.src = "https://www.youtube.com/iframe_api"; script.async = true; }
    const cleanup = () => {
      clearTimeout(timeout); script.removeEventListener("error", fail);
      if (window.onYouTubeIframeAPIReady === ready) window.onYouTubeIframeAPIReady = previous;
    };
    const fail = () => { cleanup(); if (owned) script.remove(); reject(new Error("YouTube 플레이어를 불러오지 못했습니다. 네트워크 연결을 확인하고 다시 시도해 주세요.")); };
    const ready = () => {
      try { previous?.(); } finally {
        if (window.YT?.Player) { cleanup(); resolve(window.YT); } else fail();
      }
    };
    const timeout = setTimeout(fail, 20000);
    window.onYouTubeIframeAPIReady = ready;
    script.addEventListener("error", fail, { once: true });
    if (owned) document.head.appendChild(script);
  }).catch(error => { apiPromise = undefined; throw error; });
  return apiPromise;
}

export function youtubeErrorMessage(code: number) {
  if (code === 100) return "삭제되었거나 비공개인 영상입니다. 방장에게 다른 영상 선택을 요청해 주세요.";
  if (code === 101 || code === 150) return "이 영상은 외부 사이트에서 재생할 수 없습니다. 다른 영상을 선택해 주세요.";
  if (code === 153) return "YouTube에서 사이트를 확인하지 못했습니다. Referer 또는 사이트 보안 설정 확인이 필요합니다 (153).";
  return `YouTube 영상을 재생하지 못했습니다 (${code}). 연결 상태를 확인하거나 다른 영상을 선택해 주세요.`;
}
export type PlayerFeedback = { ready: boolean; blocked: boolean; error: string; ended: boolean };
// This adapter has no REST/STOMP dependency: all player events are local only.
export function createYouTubeSync(feedback: (state: PlayerFeedback) => void, now = () => performance.now()) {
  let player: YouTubePlayer | null = null, clock: PlaybackClock | null = null;
  let videoId: string | null = null, disposed = false, cooldownUntil = 0;
  let cuePosition: number | null = null;
  let state: PlayerFeedback = { ready: false, blocked: false, error: "", ended: false };
  const emit = (patch: Partial<PlayerFeedback>) => { state = { ...state, ...patch }; feedback(state); };
  function sync(explicit = false) {
    if (disposed || !player) return;
    const s = clock?.snapshot;
    if (!s || s.status === "STOPPED" || !s.videoId) {
      if (videoId !== null) { videoId = null; cuePosition = null; player.stopVideo(); }
      if (state.blocked || state.error || state.ended) emit({ blocked: false, error: "", ended: false });
      return;
    }
    const changed = videoId !== s.videoId;
    // Duration may still describe the previous video while a new one loads.
    const duration = changed ? 0 : player.getDuration();
    const target = Math.min(targetPositionMs(clock!, now()) / 1000, duration > 0 && Number.isFinite(duration) ? duration : Infinity);
    if (changed) {
      videoId = s.videoId; cuePosition = null; cooldownUntil = now() + 2000;
      emit({ blocked: false, error: "", ended: false });
      if (s.status === "PLAYING") player.loadVideoById({ videoId, startSeconds: target });
      else { cuePosition = target; player.cueVideoById({ videoId, startSeconds: target }); }
      return;
    }
    const local = player.getPlayerState();
    if (s.status === "PAUSED") {
      if (state.error || state.blocked) { if (local === 1) player.pauseVideo(); return; }
      // Never seek a cued/unstarted video: YouTube may start it playing.
      if (local === -1 || local === 5) {
        if (cuePosition === null || Math.abs(cuePosition - target) >= 0.5) {
          cuePosition = target; player.cueVideoById({ videoId: s.videoId, startSeconds: target }); cooldownUntil = now() + 2000;
        }
      } else {
        if (local !== 2) player.pauseVideo();
        if (local !== 3 && now() >= cooldownUntil && Math.abs(player.getCurrentTime() - target) >= 0.5) {
          player.seekTo(target, true); cooldownUntil = now() + 2000;
        }
      }
      return;
    }
    if (state.error || (!explicit && (state.blocked || state.ended || local === 3 || now() < cooldownUntil))) return;
    cuePosition = null;
    if (explicit || Math.abs(player.getCurrentTime() - target) >= 1.5) {
      player.seekTo(target, true); cooldownUntil = now() + 2000;
    }
    if (explicit || local !== 1) { cooldownUntil = now() + 2000; player.playVideo(); }
  }
  return {
    setClock(next: PlaybackClock | null) {
      if (disposed) return;
      if (state.ended && next?.snapshot.revision !== clock?.snapshot.revision) emit({ ended: false });
      clock = next; sync();
    },
    ready(p: YouTubePlayer) { if (disposed) return; player = p; emit({ ready: true }); sync(); },
    tick() { sync(); },
    onStateChange(value: number) {
      if (disposed) return;
      if (value === 0) emit({ ended: true });
      if (value === 1) emit({ blocked: false });
      // Late asynchronous events must still obey a more recent pause/stop.
      if (clock?.snapshot.status !== "PLAYING" && value === 1) {
        if (clock?.snapshot.status === "PAUSED") sync(); else player?.stopVideo();
      }
    },
    onBlocked() { if (!disposed) emit({ blocked: true }); },
    onError(code: number) { if (!disposed) emit({ error: youtubeErrorMessage(code) }); },
    startLocally() {
      if (disposed || clock?.snapshot.status !== "PLAYING") return;
      emit({ blocked: false, ended: false, error: "" }); sync(true);
    },
    volume(value: number, muted: boolean) { if (disposed || !player) return; player.setVolume(Math.min(100, Math.max(0, value))); if (muted) player.mute(); else player.unMute(); },
    dispose() { disposed = true; clock = null; player = null; },
  };
}
