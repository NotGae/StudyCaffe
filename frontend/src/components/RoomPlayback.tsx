import { useEffect, useRef, useState } from "react";
import { changePlayback, playbackFeedback, playbackPositionInput, playbackPositionText } from "../services/roomPlayback";
import type { PlaybackCommand, PlaybackSnapshot, PlaybackState } from "../services/roomPlayback";
import type { PlaylistState } from "../services/roomPlaylist";
import { autoPlaybackFeedback } from "../services/roomAutoPlayback";
import type { AutoPlaybackAction, AutoPlaybackSnapshot, AutoPlaybackState } from "../services/roomAutoPlayback";
import { autoPlaybackControls, manualPlaybackAllowed } from "../services/roomAutoPlaybackControls";
import { YouTubeWatchPlayer } from "./YouTubeWatchPlayer";

export function RoomPlayback({ roomId, memberId, ownerId, state, playlist, autoPlayback, connected, apply, refresh, onAutoAction }: {
  roomId: number;
  memberId: string;
  ownerId: string;
  state: PlaybackState;
  playlist: PlaylistState;
  autoPlayback: AutoPlaybackState;
  connected: boolean;
  apply: (snapshot: PlaybackSnapshot) => void;
  refresh: () => void;
  onAutoAction: (action: AutoPlaybackAction) => Promise<AutoPlaybackSnapshot>;
}) {
  const [position, setPosition] = useState("0");
  const [pending, setPending] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [autoError, setAutoError] = useState("");
  const [autoNotice, setAutoNotice] = useState("");
  const locked = useRef(false);
  const lifetime = useRef<AbortController | null>(null);

  useEffect(() => {
    const abort = new AbortController();
    lifetime.current = abort;
    return () => {
      abort.abort();
      lifetime.current = null;
      locked.current = false;
      setPending(false);
    };
  }, [connected]);

  const snapshot = state.snapshot;
  const currentAuto = autoPlayback.snapshot;
  const owner = memberId === ownerId;
  const enabled = playlist.snapshot?.watchEnabled === true;
  // Existing manual sessions (without a server-managed playbackItem) may be
  // paused/stopped, but a QUEUED playlist item can never be started manually.
  const manualSession = manualPlaybackAllowed(currentAuto, snapshot?.revision ?? null) &&
    !autoPlayback.loading && !autoPlayback.error;
  const busy = pending || autoPlayback.pendingCommand || state.loading || playlist.loading || !!state.error || !!playlist.error || !snapshot || !connected || !manualSession;

  const controls = autoPlaybackControls({
    owner,
    connected,
    watchEnabled: enabled,
    busy: pending || autoPlayback.pendingCommand || autoPlayback.loading ||
      !!autoPlayback.error || state.loading || !!state.error ||
      playlist.loading || !!playlist.error || !playlist.snapshot,
    snapshot: currentAuto,
    latestPlaybackRevision: snapshot?.revision ?? null,
  });

  async function submit(action: "pause" | "resume" | "seek" | "stop") {
    if (!owner || !enabled || busy || !snapshot || locked.current || !lifetime.current) return;
    let command: PlaybackCommand;
    try {
      if (action === "seek") command = { action, positionMs: playbackPositionInput(position) };
      else command = { action };
    } catch (failure) { setError((failure as Error).message); return; }
    const abort = lifetime.current;
    locked.current = true; setPending(true); setError(""); setNotice("");
    try {
      const result = await changePlayback(roomId, command, snapshot.revision, abort.signal);
      if (abort.signal.aborted) return;
      apply(result);
      setNotice("재생 상태를 변경했어요.");
    } catch (failure) {
      if (!abort.signal.aborted) setError(playbackFeedback(failure));
    } finally {
      if (!abort.signal.aborted) { locked.current = false; setPending(false); refresh(); }
    }
  }

  async function submitAuto(action: AutoPlaybackAction) {
    if (!controls[action] || locked.current || !lifetime.current) return;
    const abort = lifetime.current;
    locked.current = true; setPending(true); setAutoError(""); setAutoNotice("");
    try {
      // The shared connection-scoped controller reads the current TWO revisions.
      // The UI must never send stale revisions or retry a failed POST by itself.
      await onAutoAction(action);
      if (abort.signal.aborted) return;
      setAutoNotice({
        start: "시작 요청 완료",
        stop: "중지했어요. 재개하면 이어서 재생됩니다.",
        skip: "건너뛰기 요청 완료",
      }[action]);
    } catch (failure) {
      if (!abort.signal.aborted) setAutoError(autoPlaybackFeedback(failure));
    } finally {
      if (!abort.signal.aborted) {
        locked.current = false;
        setPending(false);
        // Refresh authoritative auto, playback and playlist snapshots even on 409.
        // On 409 the service also refreshes; it never repeats the failed command.
        refresh();
      }
    }
  }

  const waiting = currentAuto?.autoPlaybackEnabled && currentAuto.status === "STOPPED" &&
    currentAuto.playbackItemId === null;
  const pausedManaged = currentAuto?.status === "PAUSED" && currentAuto.playbackItemId !== null;
  const refreshing = state.loading || autoPlayback.loading || playlist.loading;
  const statusLabel = !connected ? "연결 끊김" : refreshing || !currentAuto || !snapshot ? "상태 확인 중" :
    !enabled ? "같이보기 꺼짐" : waiting ? "신청 대기 중" :
    { STOPPED: "대기 중", PLAYING: "재생 중", PAUSED: "일시정지" }[snapshot.status];
  const reasonLabel = connected && !refreshing && currentAuto ?
    currentAuto.stopReason === "OWNER_OFFLINE" ? "방장 부재" :
    currentAuto.stopReason === "MANUAL" ? "방장 중지" : "" : "";

  return <section className="playlist-panel playback-panel" aria-label="같이보기 재생 상태" aria-busy={pending || refreshing || autoPlayback.pendingCommand}>
    <div className="playlist-heading"><h2>현재 영상</h2><button type="button" className="btn btn-sm btn-outline-secondary room-refresh" aria-label="재생 상태 새로고침" title="재생 상태 새로고침" disabled={!connected || pending || state.loading || autoPlayback.pendingCommand} onClick={refresh}>↻</button></div>
    <YouTubeWatchPlayer key={roomId} clock={connected && enabled ? state.clock : null}/>
    <div role="status" className="room-status-line"><strong>{statusLabel}</strong>
      {reasonLabel && <span>{reasonLabel}</span>}
      {connected && !refreshing && currentAuto && <span>자동재생 {currentAuto.autoPlaybackEnabled ? "켜짐" : "꺼짐"}</span>}
    </div>
    {[autoPlayback.error, state.error, error].filter(Boolean).map((message, index) => <p key={index} role="alert" className="small text-danger">{message}</p>)}
    {notice && <p role="status">{notice}</p>}

    {owner && <fieldset aria-label="방장 자동재생 제어" aria-describedby={controls.reason ? `auto-help-${roomId}` : undefined} disabled={!connected || !enabled || pending || autoPlayback.pendingCommand}>
      <legend className="visually-hidden">방장 자동재생 제어</legend>
      <div className="room-playback-actions">
        {!waiting && (!currentAuto?.autoPlaybackEnabled || pausedManaged) && <button type="button" className="btn btn-primary" disabled={!controls.start} onClick={() => void submitAuto("start")}>{pausedManaged ? "이어서 재생" : "자동재생 시작"}</button>}
        {currentAuto?.autoPlaybackEnabled && <button type="button" className={`btn ${pausedManaged ? "btn-outline-secondary" : "btn-primary"}`} disabled={!controls.stop} onClick={() => void submitAuto("stop")}>자동재생 중지</button>}
        {currentAuto?.playbackItemId != null && <button type="button" className="btn btn-outline-secondary" disabled={!controls.skip} onClick={() => void submitAuto("skip")}>건너뛰기</button>}
      </div>
      {controls.reason && <p id={`auto-help-${roomId}`} className="small text-body-secondary mt-2 mb-0">{controls.reason}</p>}
      {autoPlayback.pendingCommand && <p role="status" className="small mt-2">자동재생 명령을 처리 중입니다…</p>}
      {(autoError || autoPlayback.commandError) && <p role="alert" className="small text-danger mt-2">{autoError || autoPlayback.commandError}</p>}
      {autoNotice && <p role="status" className="small mt-2">{autoNotice}</p>}
    </fieldset>}

    <details className="room-help"><summary>자동재생 안내</summary><div>
      <p>신청한 순서대로 함께 봅니다. 방장은 재생을 시작하거나 중지하고, 현재 영상을 건너뛸 수 있어요.</p>
      <p>중지한 영상은 이어서 재생할 수 있어요. 방장이 자리를 비웠다면 돌아온 뒤 직접 재개해야 합니다.</p>
    </div></details>
    {snapshot && <details className="room-help"><summary>재생 상세 정보</summary><div>
      {snapshot.videoId && <p><a href={`https://www.youtube.com/watch?v=${snapshot.videoId}`} target="_blank" rel="noopener noreferrer">YouTube 영상 · {snapshot.videoId}<span className="visually-hidden"> (새 탭)</span></a></p>}
      <p>{!connected ? "연결 종료 전 " : ""}마지막 확인 위치 {playbackPositionText(snapshot.currentPositionMs)}</p>
      <p>확인 시각 <time dateTime={snapshot.serverTime}>{new Date(snapshot.serverTime).toLocaleString("ko-KR", { timeZone: "Asia/Seoul" })} KST</time></p>
    </div></details>}

    {owner && manualSession && <fieldset disabled={busy || !enabled} className="mt-3">
      <legend className="h6">현재 수동 영상 제어</legend>
      <label className="form-label" htmlFor={`playback-position-${roomId}`}>이동 위치 (초)</label>
      <input className="form-control mb-3" id={`playback-position-${roomId}`} type="number" min="0" step="0.001" value={position} onChange={e => setPosition(e.target.value)} aria-describedby={`playback-position-help-${roomId}`}/>
      <p id={`playback-position-help-${roomId}`} className="small text-body-secondary">현재 수동 영상의 탐색 위치입니다.</p>
      <div className="d-flex flex-wrap gap-2"><button type="button" className="btn btn-outline-secondary" disabled={snapshot?.status !== "PLAYING"} onClick={() => void submit("pause")}>일시정지</button><button type="button" className="btn btn-outline-secondary" disabled={snapshot?.status !== "PAUSED"} onClick={() => void submit("resume")}>재개</button><button type="button" className="btn btn-outline-secondary" disabled={!snapshot || snapshot.status === "STOPPED"} onClick={() => void submit("seek")}>위치 이동</button><button type="button" className="btn btn-outline-danger" disabled={!snapshot || snapshot.status === "STOPPED"} onClick={() => void submit("stop")}>정지</button></div>
    </fieldset>}
  </section>;
}
