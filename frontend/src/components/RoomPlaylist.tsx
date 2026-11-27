import { useEffect, useRef, useState } from "react";
import { ConfirmDialog } from "./ConfirmDialog";
import {
  addPlaylistVideo, canDeletePlaylistItem, deletePlaylistVideo,
  playlistFeedback, reorderPlaylist, setWatchEnabled, youtubeUrl,
} from "../services/roomPlaylist";
import type { PlaylistItem, PlaylistState } from "../services/roomPlaylist";
import { autoPlaybackFeedback } from "../services/roomAutoPlayback";
import type { AutoPlaybackAction, AutoPlaybackSnapshot, AutoPlaybackState } from "../services/roomAutoPlayback";
import type { PlaybackState } from "../services/roomPlayback";
import { autoPlaybackControls } from "../services/roomAutoPlaybackControls";
import {
  canRemoveQueuedItem, playlistQueuePolicy, reorderedPlaylistIds,
} from "../services/roomPlaylistQueuePolicy";
import "./RoomPlaylist.css";

function Thumbnail({ videoId }: { videoId: string }) {
  const [failed, setFailed] = useState(false);
  return <div className="playlist-thumbnail">
    {failed ? <span aria-label="미리보기 없음">▶</span> :
      <img src={`https://img.youtube.com/vi/${videoId}/hqdefault.jpg`}
        alt={`YouTube 영상 ${videoId} 썸네일`} loading="lazy"
        referrerPolicy="no-referrer" onError={() => setFailed(true)}/>}
  </div>;
}

export function RoomPlaylist({ roomId, memberId, ownerId, state, autoPlayback, playback, connected, refresh, onAutoAction }: {
  roomId: number;
  memberId: string;
  ownerId: string;
  state: PlaylistState;
  autoPlayback: AutoPlaybackState;
  playback: PlaybackState;
  connected: boolean;
  refresh: () => void;
  onAutoAction: (action: AutoPlaybackAction) => Promise<AutoPlaybackSnapshot>;
}) {
  const [url, setUrl] = useState("");
  const [pending, setPending] = useState(false);
  const [notice, setNotice] = useState("");
  const [error, setError] = useState("");
  const [target, setTarget] = useState<PlaylistItem | null>(null);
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
      setTarget(null);
    };
  }, [connected]);

  const owner = memberId === ownerId;
  const snapshot = state.snapshot;
  const policy = playlistQueuePolicy(snapshot, autoPlayback, playback, connected);
  const busy = pending || state.loading || autoPlayback.pendingCommand || !connected || !snapshot || !!state.error;
  const managedBusy = busy || !policy.canManageItems;
  const autoControls = autoPlaybackControls({
    owner, connected, watchEnabled: snapshot?.watchEnabled === true,
    busy: managedBusy, snapshot: autoPlayback.snapshot,
    latestPlaybackRevision: playback.snapshot?.revision ?? null,
  });

  async function mutate(action: "add" | "delete" | "order" | "settings",
    request: (signal: AbortSignal) => Promise<unknown>, success: string) {
    if (locked.current || busy || !lifetime.current) return;
    const abort = lifetime.current;
    locked.current = true; setPending(true); setError(""); setNotice("");
    try {
      await request(abort.signal);
      if (abort.signal.aborted) return;
      if (action === "add") setUrl("");
      setTarget(null);
      setNotice(success);
    } catch (failure) {
      if (!abort.signal.aborted) setError(playlistFeedback(failure, action));
    } finally {
      if (!abort.signal.aborted) {
        locked.current = false; setPending(false);
        // 409/other failures never trigger an automatic retry; refresh all 3 snapshots.
        refresh();
      }
    }
  }

  function add(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy || !snapshot?.watchEnabled) return;
    try { youtubeUrl(url); } catch (failure) { setError((failure as Error).message); return; }
    void mutate("add", signal => addPlaylistVideo(roomId, url, signal), "영상을 신청했습니다.");
  }

  function move(index: number, step: -1 | 1) {
    if (!owner || managedBusy || !snapshot) return;
    const ids = reorderedPlaylistIds(snapshot.items, index, step, policy.currentItemId);
    if (!ids) return;
    void mutate("order", signal => reorderPlaylist(roomId, ids, signal), "대기열 순서를 변경했습니다.");
  }

  async function skipCurrent(itemId: number) {
    if (!owner || !policy.canManageItems || !autoControls.skip ||
      policy.currentItemId !== itemId || locked.current || !lifetime.current) return;
    const abort = lifetime.current;
    locked.current = true; setPending(true); setError(""); setNotice("");
    try {
      // Uses the shared connection controller's CURRENT playback & auto revisions.
      // Never convert a DELETE into SKIP or retry a failed SKIP automatically.
      await onAutoAction("skip");
      if (!abort.signal.aborted) setNotice("건너뛰기 요청 완료");
    } catch (failure) {
      if (!abort.signal.aborted) setError(autoPlaybackFeedback(failure));
    } finally {
      if (!abort.signal.aborted) {
        locked.current = false; setPending(false);
        refresh();
      }
    }
  }

  const errors = <>
    {error && <p role="alert" className="text-danger small">{error}</p>}
    {state.error && <p role="alert" className="text-danger small">{state.error}</p>}
    {autoPlayback.error && <p role="alert" className="text-danger small">{autoPlayback.error}</p>}
  </>;
  const queueLabel = !connected ? "연결 끊김" : state.loading || autoPlayback.loading || playback.loading || !autoPlayback.snapshot ? "상태 확인 중" :
    snapshot?.watchEnabled === false ? "같이보기 꺼짐" :
    autoPlayback.snapshot.stopReason === "OWNER_OFFLINE" ? "방장 부재 · 신청 가능" :
    autoPlayback.snapshot.status === "PAUSED" ? "일시정지" :
    autoPlayback.snapshot.status === "PLAYING" ? "재생 중" :
    autoPlayback.snapshot.autoPlaybackEnabled ? "신청 대기 중" : "시작 대기 중";

  return <section className="playlist-panel" aria-label="YouTube 공동 재생목록"
    aria-busy={pending || state.loading || autoPlayback.pendingCommand}>
    <div className="playlist-heading">
      <h2>영상 대기열 <span className="queue-count">({snapshot?.items.length ?? "—"})</span></h2>
      <button type="button" className="btn btn-sm btn-outline-secondary room-refresh" aria-label="대기열 새로고침" title="대기열 새로고침"
        disabled={!connected || pending || state.loading || autoPlayback.pendingCommand} onClick={refresh}>↻</button>
    </div>

    <div className="playlist-setting">
      <span className="queue-state">{queueLabel}</span>
      {owner && <button type="button" role="switch" aria-checked={snapshot?.watchEnabled ?? false}
        aria-label="같이보기" className="btn btn-sm btn-outline-primary" disabled={busy}
        onClick={() => void mutate("settings", signal => setWatchEnabled(roomId, !snapshot!.watchEnabled, signal), "같이보기 설정을 변경했습니다.")}>
        {snapshot?.watchEnabled ? "같이보기 끄기" : "같이보기 켜기"}
      </button>}
    </div>

    {policy.syncWarning && <p className="small playlist-sync-warning">목록 동기화 중 · 삭제와 순서 변경은 잠시 기다려 주세요. 계속되면 새로고침해 주세요.</p>}
    {notice && <p role="status">{notice}</p>}
    {!target && errors}

    <form className="playlist-add" onSubmit={add}>
      <label htmlFor={`playlist-url-${roomId}`}>YouTube 영상 URL</label>
      <div className="playlist-input-row">
        <input id={`playlist-url-${roomId}`} type="url" className="form-control"
          value={url} onChange={e => setUrl(e.target.value)}
          placeholder="YouTube 링크를 붙여 넣으세요" maxLength={2048}
          aria-describedby={snapshot?.watchEnabled === false ? `queue-off-${roomId}` : undefined}
          disabled={busy || !snapshot?.watchEnabled} required/>
        <button type="submit" className="btn btn-primary"
          disabled={busy || !snapshot?.watchEnabled || !url.trim()}>신청</button>
      </div>
      {snapshot?.watchEnabled === false && <p id={`queue-off-${roomId}`} className="small text-body-secondary mt-2">같이보기가 꺼져 있어 신청할 수 없어요.{!owner && " 방장에게 켜 달라고 요청해 주세요."}</p>}
    </form>

    {snapshot && !snapshot.items.length && <div className="queue-empty"><strong>첫 영상을 신청해 보세요</strong><p>위에 YouTube 링크를 붙여 넣으면 됩니다.</p></div>}
    <ol className="playlist-items" aria-label="영상 대기열 목록" tabIndex={snapshot && snapshot.items.length > 4 ? 0 : undefined}>
      {snapshot?.items.map((item, index) => {
        const current = item.id === policy.currentItemId;
        const allowedToDelete = canDeletePlaylistItem(memberId, ownerId, item) && !current;
        const canMoveUp = owner && !!reorderedPlaylistIds(snapshot.items, index, -1, policy.currentItemId);
        const canMoveDown = owner && !!reorderedPlaylistIds(snapshot.items, index, 1, policy.currentItemId);
        return <li key={item.id} className={`playlist-item ${current ? "playlist-item-current" : ""}`}
          aria-current={current ? "true" : undefined}>
          <Thumbnail videoId={item.videoId}/>
          <div className="playlist-item-info">
            <a href={`https://www.youtube.com/watch?v=${item.videoId}`} target="_blank" rel="noopener noreferrer">
              YouTube 영상 · {item.videoId}<span className="visually-hidden"> (새 탭)</span>
            </a>
            <div className="queue-item-meta"><span>{index + 1}번째</span>
              {item.addedBy === memberId && <span>내 신청</span>}
              {current && <span className="queue-current-label">{!connected || !policy.canManageItems ? "현재 항목 · 확인 필요" : autoPlayback.snapshot?.status === "PAUSED" ? "일시정지" : "재생 중"}</span>}
            </div>
          </div>
          <div className="playlist-item-actions">
            {owner && <>
              <button type="button" className="btn btn-sm btn-outline-secondary"
                aria-label={`${item.videoId} 위로 이동`} title="위로 이동 · 현재 영상의 자리는 고정됩니다" disabled={managedBusy || !canMoveUp}
                onClick={() => move(index, -1)}>↑</button>
              <button type="button" className="btn btn-sm btn-outline-secondary"
                aria-label={`${item.videoId} 아래로 이동`} title="아래로 이동 · 현재 영상의 자리는 고정됩니다" disabled={managedBusy || !canMoveDown}
                onClick={() => move(index, 1)}>↓</button>
            </>}
            {current ? <>
              {owner ? <button type="button" className="btn btn-sm btn-outline-secondary"
                disabled={!policy.canManageItems || pending || !autoControls.skip}
                onClick={() => void skipCurrent(item.id)}>건너뛰기</button>
                : <span className="visually-hidden">현재 영상은 삭제할 수 없습니다.</span>}
            </> : allowedToDelete && <button type="button" className="btn btn-sm btn-outline-danger"
              disabled={managedBusy} onClick={() => { setError(""); setTarget(item); }}>삭제</button>}
          </div>
        </li>;
      })}
    </ol>
    <details className="room-help"><summary>대기열 안내</summary><div>
      <p>신청한 순서대로 재생됩니다. 내 신청 영상은 삭제할 수 있고, 방장은 다른 회원의 신청과 순서도 관리할 수 있어요.</p>
      <p>현재 영상은 자리가 고정됩니다. 다음 영상으로 넘어가려면 방장이 건너뛰기를 사용해 주세요.</p>
      <p>{policy.description}</p>
    </div></details>

    {target && <ConfirmDialog title="이 영상을 대기열에서 삭제할까요?" confirmLabel="삭제" danger
      pending={pending || state.loading || autoPlayback.pendingCommand || autoPlayback.loading || playback.loading}
      onClose={() => { setTarget(null); setError(""); }}
      onConfirm={() => {
        const latest = snapshot?.items.find(item => item.id === target.id);
        if (latest && canRemoveQueuedItem(memberId, ownerId, latest, policy) && !busy) {
          void mutate("delete", signal => deletePlaylistVideo(roomId, target.id, signal), "대기열에서 영상을 삭제했습니다.");
        } else {
          setTarget(null);
          setError("삭제 직전에 영상 상태가 변경되었습니다. 최신 목록을 확인해 주세요.");
          refresh();
        }
      }}>
      <p>YouTube 영상 · {target.videoId}</p>
      {errors}
    </ConfirmDialog>}
  </section>;
}
