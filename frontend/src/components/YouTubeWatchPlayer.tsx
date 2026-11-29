import { useEffect, useRef, useState } from "react";
import { createYouTubeSync, loadYouTubeAPI } from "../services/youtubePlayer";
import type { PlayerFeedback, YouTubePlayer } from "../services/youtubePlayer";
import type { PlaybackClock } from "../services/playbackClock";
import "./YouTubeWatchPlayer.css";

export function YouTubeWatchPlayer({ clock }: { clock: PlaybackClock | null }) {
  const host = useRef<HTMLDivElement>(null);
  const sync = useRef<ReturnType<typeof createYouTubeSync> | null>(null);
  const latest = useRef(clock);
  const audio = useRef({ volume: 50, muted: true });
  const [volume, setVolume] = useState(50);
  const [muted, setMuted] = useState(true);
  const [audioOnly, setAudioOnly] = useState(() => {
    try { return window.localStorage.getItem("studycaffe:yt-audio-only") === "1"; } catch { return false; }
  });
  const [attempt, setAttempt] = useState(0);
  const [loaderError, setLoaderError] = useState("");
  const [feedback, setFeedback] = useState<PlayerFeedback>({ ready: false, blocked: false, error: "", ended: false });
  useEffect(() => { latest.current = clock; sync.current?.setClock(clock); }, [clock]);
  useEffect(() => {
    const container = host.current;
    if (!container) return;
    let disposed = false;
    let player: YouTubePlayer | undefined;
    let readyTimeout: ReturnType<typeof setTimeout> | undefined;
    const adapter = createYouTubeSync(setFeedback);
    sync.current = adapter;
    adapter.setClock(latest.current);
    const mount = document.createElement("div");
    container.appendChild(mount);
    void loadYouTubeAPI().then(api => {
      if (disposed) return;
      readyTimeout = setTimeout(() => { if (!disposed) setLoaderError("YouTube 플레이어 응답이 없습니다. 네트워크나 사이트 보안 설정을 확인해 주세요."); }, 20000);
      player = new api.Player(mount, {
        width: "100%", height: "100%",
        playerVars: { playsinline: 1, origin: window.location.origin, controls: 0, disablekb: 1, fs: 0 },
        events: {
          onReady: event => {
            if (disposed) return;
            clearTimeout(readyTimeout); setLoaderError("");
            // Mute before the first load to improve autoplay compatibility.
            event.target.setVolume(audio.current.volume);
            if (audio.current.muted) event.target.mute(); else event.target.unMute();
            adapter.ready(event.target);
          },
          onStateChange: event => { if (!disposed) adapter.onStateChange(event.data); },
          onError: event => { if (!disposed) adapter.onError(event.data); },
          onAutoplayBlocked: () => { if (!disposed) adapter.onBlocked(); },
        },
      });
    }).catch(error => { if (!disposed) setLoaderError(error instanceof Error ? error.message : "플레이어를 불러오지 못했습니다."); });
    const interval = window.setInterval(() => { if (!document.hidden) adapter.tick(); }, 5000);
    const restore = () => { if (!document.hidden) adapter.tick(); };
    document.addEventListener("visibilitychange", restore);
    return () => {
      disposed = true; clearTimeout(readyTimeout); window.clearInterval(interval); document.removeEventListener("visibilitychange", restore);
      adapter.dispose(); if (sync.current === adapter) sync.current = null;
      const activePlayer = player;
      player = undefined;
      try {
        activePlayer?.destroy();
      } catch (error) {
        console.warn("YouTube player destroy failed", error);
      } finally {
        container.replaceChildren();
      }
    };
  }, [attempt]);
  const stopped = !clock || clock.snapshot.status === "STOPPED";
  function retry() { setLoaderError(""); setFeedback({ ready: false, blocked: false, error: "", ended: false }); setAttempt(value => value + 1); }
  function toggleAudioOnly() {
    setAudioOnly(prev => {
      const next = !prev;
      try { window.localStorage.setItem("studycaffe:yt-audio-only", next ? "1" : "0"); } catch { /* ignore */ }
      return next;
    });
  }
  return <div className="watch-player">
    <div className={`watch-player-viewport ${audioOnly ? "is-audio-only" : ""}`} hidden={stopped} ref={host} aria-label="함께 보는 YouTube 영상" />
    {!stopped && audioOnly && <div className="watch-player-audio-banner" role="status">오디오 집중 모드 · 화면을 숨기고 소리만 재생 중이에요</div>}
    {stopped && <p className="watch-player-wait">함께 볼 영상을 기다리고 있어요.</p>}
    {!feedback.ready && !loaderError && !stopped && <p role="status">YouTube 플레이어를 준비하고 있습니다…</p>}
    {loaderError && <p role="alert">{loaderError} <button type="button" className="btn btn-sm btn-outline-secondary" onClick={retry}>플레이어 다시 불러오기</button></p>}
    {feedback.error && <p role="alert">{feedback.error} <button type="button" className="btn btn-sm btn-outline-secondary" onClick={retry}>플레이어 다시 불러오기</button></p>}
    {feedback.blocked && !stopped && <p role="status">브라우저가 자동재생을 차단했습니다. 재생 시작을 눌러 주세요.</p>}
    {feedback.ended && !stopped && <p role="status">영상이 끝났어요. 다음 재생 상태를 기다리고 있습니다.</p>}
    <div className="watch-player-audio">
      {clock?.snapshot.status === "PLAYING" && <button type="button" className="btn btn-sm btn-outline-primary" disabled={!feedback.ready || !!loaderError || !!feedback.error} onClick={() => sync.current?.startLocally()}>재생 시작</button>}
      <button type="button" className="btn btn-sm btn-outline-secondary" disabled={!feedback.ready} aria-pressed={muted} onClick={() => {
        const next = !muted; audio.current = { volume, muted: next }; setMuted(next); sync.current?.volume(volume, next);
      }}>{muted ? "내 기기 소리 켜기" : "내 기기 음소거"}</button>
      {!stopped && <button type="button" className="btn btn-sm btn-outline-secondary" aria-pressed={audioOnly} onClick={toggleAudioOnly}>{audioOnly ? "영상 보기" : "영상 숨기기"}</button>}
      <label>내 기기 음량 <input type="range" min="0" max="100" value={volume} disabled={!feedback.ready} onChange={event => {
        const next = Number(event.target.value); audio.current = { volume: next, muted }; setVolume(next); sync.current?.volume(next, muted);
      }}/></label>
    </div>
    <details className="room-help"><summary>소리와 재생 도움말</summary><div><p>소리와 음량은 내 기기에만 적용돼요. 영상이 시작되지 않으면 재생 시작을 눌러 주세요.</p></div></details>
  </div>;
}
