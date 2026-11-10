import { canDeletePlaylistItem } from "./roomPlaylist.ts";
import type { PlaylistItem, PlaylistResponse } from "./roomPlaylist.ts";
import type { AutoPlaybackState } from "./roomAutoPlayback.ts";
import type { PlaybackState } from "./roomPlayback.ts";

/**
 * Presentation and optimistic UI guards only. The server locks the room and
 * authorizes QUEUED-only DELETE and the immutable PLAYING reorder slot.
 * The public playlist response does not expose an item's queueStatus.
 */
export type PlaylistQueuePolicy = {
  currentItemId: number | null;
  canManageItems: boolean;
  title: string;
  description: string;
  syncWarning: string;
};

export function playlistQueuePolicy(
  playlist: PlaylistResponse | null,
  auto: AutoPlaybackState,
  playback: PlaybackState,
  connected: boolean,
): PlaylistQueuePolicy {
  const currentItemId = auto.snapshot?.playbackItemId ?? null;
  let title = "자동재생 상태 확인 중";
  let description = "최신 재생 상태와 대기열을 조회하고 있습니다.";
  if (!connected) {
    title = "서버 연결 끊김";
    description = "연결이 복구되면 대기열을 다시 조회합니다.";
  } else if (playlist?.watchEnabled === false) {
    title = "같이보기 OFF";
    description = "새 영상 신청이 중단되어 있습니다. 기존 대기열과 재생 상태는 서버에 보존됩니다.";
  } else if (auto.snapshot) {
    const s = auto.snapshot;
    if (s.stopReason === "OWNER_OFFLINE") {
      title = "방장 연결 종료로 자동재생 중단";
      description = "신청은 계속할 수 있습니다. 방장이 복귀한 뒤 직접 재시작해야 합니다.";
    } else if (s.status === "PAUSED" && s.playbackItemId !== null) {
      title = "현재 영상 일시정지";
      description = s.stopReason === "MANUAL" ? "방장이 중지했습니다. 재생 위치와 대기열은 보존됩니다." : "재생 위치를 보존 중입니다. 방장의 재시작을 기다립니다.";
    } else if (s.autoPlaybackEnabled && s.status === "PLAYING" && s.playbackItemId !== null) {
      title = "FIFO 자동재생 중";
      description = "등록된 순서에 따라 재생됩니다. 다음 영상으로 진행되지 않으면 최신 상태를 새로고침해 주세요.";
    } else if (s.autoPlaybackEnabled && s.status === "STOPPED") {
      title = "자동재생 ON · 대기 중";
      description = playlist?.items.length ? "신청된 영상이 있습니다. 서버의 다음 진행 상태를 확인해 주세요." : "새 영상 신청을 기다리고 있습니다.";
    } else if (s.status !== "STOPPED" && s.playbackItemId === null) {
      title = "기존 수동 재생 상태";
      description = "현재 영상은 자동 대기열 항목과 연결되지 않았습니다.";
    } else if (!s.autoPlaybackEnabled) {
      title = "자동재생 OFF";
      description = s.stopReason === "MANUAL" ? "방장이 자동재생을 중지했습니다. 대기열은 보존됩니다." : "영상 신청은 가능하며, 재생은 방장의 시작 명령을 기다립니다.";
    }
  }

  const a = auto.snapshot;
  const p = playback.snapshot;
  const matchingRoom = !!playlist && !!a && !!p && a.roomId === playlist.roomId && p.roomId === playlist.roomId;
  const matchingPlayback = !!a && !!p && a.revision === p.revision && a.videoId === p.videoId && a.status === p.status;
  const currentVisible = currentItemId === null || !!playlist?.items.some(item =>
    item.id === currentItemId && item.videoId === a?.videoId);
  const canManageItems = connected && matchingRoom && matchingPlayback && currentVisible &&
    !auto.loading && !auto.error && !auto.pendingCommand &&
    !playback.loading && !playback.error;
  const syncWarning = connected && !!playlist && !canManageItems ?
    "재생 상태와 대기열의 최신 일치 여부를 확인하고 있습니다. 삭제·순서 변경·건너뛰기는 재조회 후 이용해 주세요." : "";

  return { currentItemId, canManageItems, title, description, syncWarning };
}

export function canRemoveQueuedItem(
  memberId: string, ownerId: string, item: PlaylistItem,
  policy: PlaylistQueuePolicy,
): boolean {
  return policy.canManageItems && item.id !== policy.currentItemId &&
    canDeletePlaylistItem(memberId, ownerId, item);
}

/** The backend requires *all* IDs and keeps the PLAYING item's index fixed. */
export function reorderedPlaylistIds(
  items: readonly PlaylistItem[], index: number, step: -1 | 1,
  currentItemId: number | null,
): number[] | null {
  const next = index + step;
  if (!Number.isSafeInteger(index) || index < 0 || index >= items.length ||
    (step !== -1 && step !== 1) || next < 0 || next >= items.length ||
    items[index]?.id === currentItemId || items[next]?.id === currentItemId) return null;
  const ids = items.map(item => item.id);
  [ids[index], ids[next]] = [ids[next], ids[index]];
  return ids;
}
