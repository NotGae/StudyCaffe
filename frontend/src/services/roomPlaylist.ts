import { apiFetch, ApiError } from "./api.ts";
export type PlaylistItem = { id: number; videoId: string; sortOrder: number; addedBy: string; createdAt: string };
export type PlaylistResponse = { roomId: number; watchEnabled: boolean; items: PlaylistItem[] };
export type PlaylistState = { snapshot: PlaylistResponse | null; loading: boolean; error: string };
export const emptyPlaylist = (): PlaylistState => ({ snapshot: null, loading: false, error: "" });
const videoIdPattern = /^[A-Za-z0-9_-]{11}$/;
const positiveId = (id: number) => Number.isSafeInteger(id) && id > 0;
function invalid(): never { throw new Error("재생목록 응답을 확인하지 못했습니다."); }
function parseItem(value: unknown): PlaylistItem {
  if (!value || typeof value !== "object") return invalid();
  const item = value as PlaylistItem;
  if (!positiveId(item.id) || typeof item.videoId !== "string" || !videoIdPattern.test(item.videoId) ||
    !Number.isSafeInteger(item.sortOrder) || item.sortOrder < 0 || typeof item.addedBy !== "string" || !item.addedBy.trim() ||
    typeof item.createdAt !== "string" || !Number.isFinite(Date.parse(item.createdAt))) return invalid();
  return { id: item.id, videoId: item.videoId, sortOrder: item.sortOrder, addedBy: item.addedBy, createdAt: item.createdAt };
}
export function parsePlaylist(value: unknown, roomId: number): PlaylistResponse {
  if (!value || typeof value !== "object") return invalid();
  const data = value as PlaylistResponse;
  if (data.roomId !== roomId || typeof data.watchEnabled !== "boolean" || !Array.isArray(data.items)) return invalid();
  const items = data.items.map(parseItem).sort((a, b) => a.sortOrder - b.sortOrder);
  if (new Set(items.map(i => i.id)).size !== items.length || new Set(items.map(i => i.videoId)).size !== items.length ||
    new Set(items.map(i => i.sortOrder)).size !== items.length) return invalid();
  return { roomId, watchEnabled: data.watchEnabled, items };
}
const root = (roomId: number) => {
  if (!positiveId(roomId)) throw new Error("스터디룸을 확인해 주세요.");
  return `/study-rooms/${roomId}`;
};
export async function getPlaylist(roomId: number, signal?: AbortSignal) {
  return parsePlaylist(await apiFetch<unknown>(`${root(roomId)}/playlist`, { signal }, 200), roomId);
}
// The server remains the authority for URL parsing, existence and permissions.
export function youtubeUrl(value: string): string {
  const text = value.trim();
  if (!text || value.length > 2048) throw new Error("YouTube 영상 URL을 입력해 주세요 (최대 2048자).");
  let url: URL;
  try { url = new URL(text); } catch { throw new Error("올바른 YouTube HTTPS URL을 입력해 주세요."); }
  const hosts = ["youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com", "youtu.be", "www.youtube-nocookie.com"];
  if (url.protocol !== "https:" || !hosts.includes(url.hostname) || url.username || url.password || url.port) {
    throw new Error("올바른 YouTube HTTPS URL을 입력해 주세요.");
  }
  if (url.pathname === "/playlist" || url.pathname.startsWith("/playlist/")) {
    throw new Error("재생목록이 아닌 단일 YouTube 영상 링크를 입력해 주세요.");
  }
  return text;
}
export async function addPlaylistVideo(roomId: number, url: string, signal?: AbortSignal) {
  return parseItem(await apiFetch<unknown>(`${root(roomId)}/playlist/items`, { method: "POST", body: JSON.stringify({ url: youtubeUrl(url) }), signal }, 201));
}
export async function deletePlaylistVideo(roomId: number, itemId: number, signal?: AbortSignal) {
  if (!positiveId(itemId)) throw new Error("영상 항목을 확인해 주세요.");
  await apiFetch<void>(`${root(roomId)}/playlist/items/${itemId}`, { method: "DELETE", signal }, 204);
}
export async function reorderPlaylist(roomId: number, itemIds: number[], signal?: AbortSignal) {
  if (itemIds.some(id => !positiveId(id)) || new Set(itemIds).size !== itemIds.length) throw new Error("영상 순서를 다시 확인해 주세요.");
  return parsePlaylist(await apiFetch<unknown>(`${root(roomId)}/playlist/items/order`, { method: "PATCH", body: JSON.stringify({ itemIds }), signal }, 200), roomId);
}
export async function setWatchEnabled(roomId: number, enabled: boolean, signal?: AbortSignal) {
  const result = await apiFetch<{ roomId: number; watchEnabled: boolean }>(`${root(roomId)}/watch-settings`, { method: "PATCH", body: JSON.stringify({ enabled }), signal }, 200);
  if (!result || result.roomId !== roomId || typeof result.watchEnabled !== "boolean") return invalid();
  return result;
}
export const canDeletePlaylistItem = (memberId: string, ownerId: string, item: PlaylistItem) => memberId === ownerId || memberId === item.addedBy;
export function playlistFeedback(error: unknown, action: "read" | "add" | "delete" | "order" | "settings") {
  if (error instanceof ApiError) {
    if (error.status === 401) return "로그인이 만료되었습니다. 다시 로그인해 주세요.";
    if (error.status === 400) return action === "order" ? "목록이 변경되었거나 순서가 올바르지 않습니다. 최신 목록을 확인하고 다시 시도해 주세요." : `${error.message} 입력값과 최신 목록을 확인해 주세요.`;
    if (error.status === 403) return `${error.message} ${action === "add" ? "같이보기 ON 여부와 현재 방 소속을 확인해 주세요." : "현재 방 소속과 변경 권한을 확인해 주세요."}`;
    if (error.status === 404) return "방이나 영상 항목을 찾을 수 없습니다. 최신 목록을 확인해 주세요.";
    if (error.status === 409) {
      if (action === "delete") return "재생 중인 영상은 삭제할 수 없습니다. 방장은 건너뛰기를 사용해 주세요. 최신 목록을 확인해 주세요.";
      if (action === "order") return "현재 재생 항목의 순서는 바꿀 수 없습니다. 최신 목록을 확인해 주세요.";
      return "이미 등록된 영상이거나 목록이 변경되었습니다. 최신 목록을 확인해 주세요.";
    }
  }
  if (action === "read") return "재생목록을 불러오지 못했습니다. 다시 조회해 주세요.";
  return "처리 결과를 확인하지 못했습니다. 중복 요청 전에 목록을 새로고침해 주세요.";
}
// One controller per STOMP connection, matching roster/presence lifetime and queued refresh policy.
export function createRoomPlaylist(roomId: number, changed: (state: PlaylistState) => void, denied: () => void, fetchSnapshot = getPlaylist) {
  let state = emptyPlaylist();
  let stopped = false, started = false, pending = false;
  const abort = new AbortController();
  const emit = () => changed({ ...state });
  async function refresh() {
    if (stopped || !started) return;
    if (state.loading) { pending = true; return; }
    state = { ...state, loading: true, error: "" }; emit();
    try {
      const snapshot = parsePlaylist(await fetchSnapshot(roomId, abort.signal), roomId);
      if (!stopped) { state = { snapshot, loading: false, error: "" }; emit(); }
    } catch (error) {
      if (stopped) return;
      const forbidden = error instanceof ApiError && [401, 403].includes(error.status);
      state = { snapshot: forbidden ? null : state.snapshot, loading: false, error: playlistFeedback(error, "read") }; emit();
      if (forbidden) { stopped = true; abort.abort(); denied(); }
    } finally {
      if (pending && !stopped) { pending = false; void refresh(); }
    }
  }
  return {
    start() { if (!stopped && !started) { started = true; void refresh(); } },
    refresh,
    receive(topic: "playlist" | "watch-settings", body: string) {
      if (stopped) return;
      try {
        const event = JSON.parse(body);
        if (!event || event.roomId !== roomId) return;
        if ((topic === "playlist" && event.type === "PLAYLIST_CHANGED") ||
          (topic === "watch-settings" && event.type === "WATCH_SETTINGS_CHANGED" && typeof event.watchEnabled === "boolean")) void refresh();
      } catch { /* Invalid frames must not disrupt chat or the existing connection. */ }
    },
    dispose() { stopped = true; abort.abort(); pending = false; state = emptyPlaylist(); emit(); },
  };
}
