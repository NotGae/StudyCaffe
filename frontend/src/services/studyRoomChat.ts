import { createRoomAutoPlayback } from "./roomAutoPlayback.ts";
import type { AutoPlaybackState, AutoPlaybackSnapshot, AutoPlaybackAction } from "./roomAutoPlayback.ts";
import { createRoomPlayback } from "./roomPlayback.ts";
import type { PlaybackState, PlaybackSnapshot } from "./roomPlayback.ts";
import { createRoomPlaylist } from "./roomPlaylist.ts";
import type { PlaylistState } from "./roomPlaylist.ts";
import { Client } from "@stomp/stompjs";
import type { StompSubscription } from "@stomp/stompjs";
import { createRoomPresence } from "./studyRoomPresence.ts";
import type { PresenceState } from "./studyRoomPresence.ts";
import { createRoomStudyStatus } from "./roomStudyStatus.ts";
import type { RoomStudyStatusState } from "./roomStudyStatus.ts";
import { loadRootData } from "./myStudyRoom.ts";
import { rooms } from "./studyRooms.ts";

export type ChatMessage = { id: number; roomId: number; senderId: string; senderName: string; content: string; createdAt: string };
export type ChatStatus = "connecting" | "connected" | "disconnected" | "error";
export const REACTION_EMOJIS = ["☕", "🔥", "👏"] as const;
export type ReactionEmoji = (typeof REACTION_EMOJIS)[number];
export type ReactionMessage = { roomId: number; senderId: string; targetMemberId: string; emoji: ReactionEmoji };
export function parseReaction(body: string, roomId: number): ReactionMessage | null {
  try {
    const parsed = JSON.parse(body) as Partial<ReactionMessage>;
    if (!parsed || parsed.roomId !== roomId || typeof parsed.senderId !== "string" || typeof parsed.targetMemberId !== "string") return null;
    if (!REACTION_EMOJIS.includes(parsed.emoji as ReactionEmoji)) return null;
    return parsed as ReactionMessage;
  } catch {
    return null;
  }
}
export function chatUrl(location: { protocol: string; host: string }) {
  return `${location.protocol === "https:" ? "wss:" : "ws:"}//${location.host}/ws`;
}
// Java String.length and JS string.length both count UTF-16 code units.
// Match Java Character.isWhitespace (including its non-breaking-space exclusions).
export function chatContent(value: string) {
  // eslint-disable-next-line no-control-regex -- Java strip includes these whitespace control characters.
  const content = value.replace(/^[\u0009-\u000d\u001c-\u0020\u1680\u2000-\u2006\u2008-\u200a\u2028\u2029\u205f\u3000]+|[\u0009-\u000d\u001c-\u0020\u1680\u2000-\u2006\u2008-\u200a\u2028\u2029\u205f\u3000]+$/g, "");
  if (!content || value.length > 500) throw new Error("채팅은 공백만 제외하고 1~500자로 입력해 주세요.");
  return content;
}
export function validateChatMessage(m: ChatMessage, roomId: number): ChatMessage {
  if (!m || !Number.isSafeInteger(m.id) || m.id <= 0 || m.roomId !== roomId ||
    typeof m.senderId !== "string" || typeof m.senderName !== "string" ||
    typeof m.content !== "string" || typeof m.createdAt !== "string" || !Number.isFinite(Date.parse(m.createdAt))) {
    throw new Error("채팅 응답을 확인하지 못했습니다.");
  }
  return m;
}

export function parseChat(body: string, roomId: number): ChatMessage {
  return validateChatMessage(JSON.parse(body), roomId);
}
export function appendChat(messages: ChatMessage[], message: ChatMessage) {
  return messages.some(m => m.id === message.id) ? messages : [...messages, message].sort((a, b) => a.id - b.id);
}
const chatTimeFormatter = new Intl.DateTimeFormat("ko-KR", {
  timeZone: "Asia/Seoul", month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit",
});
export const chatTime = (date: string) => chatTimeFormatter.format(new Date(date));

let closing: Promise<void> = Promise.resolve();
export function createChat(roomId: number, memberId: string, callbacks: {
  message: (message: ChatMessage) => void;
  reaction?: (reaction: ReactionMessage) => void;
  presence?: (state: PresenceState) => void;
  studyStatus?: (state: RoomStudyStatusState) => void;
  refreshRoster?: () => void;
  playlist?: (state: PlaylistState) => void;
  playback?: (state: PlaybackState) => void;
  autoPlayback?: (state: AutoPlaybackState) => void;
  status: (status: ChatStatus, reason?: string, retryable?: boolean) => void;
}, dependencies = {
  makeClient: () => new Client(),
  authorize: async (signal: AbortSignal) => {
    const root = await loadRootData(signal);
    return root.authStatus === "authenticated" && root.member?.id === memberId &&
      root.membership.status === "ready" && root.membership.roomId === roomId &&
      (await rooms.get(String(roomId), signal)).status === "ACTIVE";
  },
  location: window.location,
}) {
  const client = dependencies.makeClient();
  const abort = new AbortController();
  let stopped = false;
  let ready = false;
  const subscriptions: StompSubscription[] = [];
  const presence = callbacks.presence ? createRoomPresence(roomId, memberId, callbacks.presence,
    () => fail("온라인 상태 조회 권한을 확인하지 못했습니다. 로그인과 소속 방을 확인해 주세요.")) : null;
  const studyStatus = callbacks.studyStatus ? createRoomStudyStatus(roomId, callbacks.studyStatus,
    () => fail("공부 상태 조회 권한을 확인하지 못했습니다. 로그인과 소속 방을 확인해 주세요.")) : null;
  const playlist = callbacks.playlist ? createRoomPlaylist(roomId, callbacks.playlist,
    () => fail("재생목록 조회 권한을 확인하지 못했습니다.", true)) : null;
  const playback = callbacks.playback ? createRoomPlayback(roomId, callbacks.playback,
    () => fail("재생 상태 조회 권한을 확인하지 못했습니다.", true)) : null;
  const autoPlayback = callbacks.autoPlayback ? createRoomAutoPlayback(roomId, callbacks.autoPlayback,
    () => fail("자동재생 상태 조회 권한을 확인하지 못했습니다.", true)) : null;
  const stop = () => {
    if (stopped) return closing;
    stopped = true; ready = false; abort.abort(); presence?.dispose(); studyStatus?.dispose(); playlist?.dispose(); playback?.dispose(); autoPlayback?.dispose();
    for (const subscription of subscriptions.splice(0)) {
      try { subscription?.unsubscribe(); } catch { /* Socket may already be closed. */ }
    }
    // Simple Broker has no DISCONNECT receipts; force closes without waiting for one.
    closing = client.deactivate({ force: true }).catch(() => undefined);
    return closing;
  };
  const fail = (reason: string, retryable = false) => {
    if (stopped) return;
    callbacks.status("error", reason, retryable);
    void stop();
  };
  client.configure({
    brokerURL: chatUrl(dependencies.location), reconnectDelay: 0, connectionTimeout: 10000,
    connectHeaders: {}, debug: () => {}, heartbeatIncoming: 10000, heartbeatOutgoing: 10000,
    onConnect: () => {
      if (stopped) return;
      if (callbacks.refreshRoster) subscriptions.push(client.subscribe(`/topic/rooms/${roomId}/members`, frame => {
        if (stopped) return;
        try {
          const event: unknown = JSON.parse(frame.body);
          if (!event || typeof event !== "object" || !("roomId" in event) || event.roomId !== roomId ||
            !("type" in event) || event.type !== "ROSTER_CHANGED") return;
          // Each existing snapshot controller coalesces bursts behind its in-flight request.
          callbacks.refreshRoster?.();
          void presence?.refresh();
          void studyStatus?.refresh(true);
        } catch { /* Ignore malformed invalidations; reconnect/visibility restores snapshots. */ }
      }));
      if (presence) subscriptions.push(client.subscribe(`/topic/rooms/${roomId}/presence`, frame => presence.receive(frame.body)));
      if (studyStatus) subscriptions.push(client.subscribe(`/topic/rooms/${roomId}/study-status`, frame => studyStatus.receive(frame.body)));
      subscriptions.push(client.subscribe(`/topic/rooms/${roomId}/chat`, frame => {
        if (stopped) return;
        try { callbacks.message(parseChat(frame.body, roomId)); }
        catch { fail("수신 메시지를 확인하지 못했습니다. 다시 연결해 주세요."); }
      }));
      if (callbacks.reaction) subscriptions.push(client.subscribe(`/topic/rooms/${roomId}/reactions`, frame => {
        if (stopped) return;
        const parsed = parseReaction(frame.body, roomId);
        if (parsed) callbacks.reaction?.(parsed);
      }));
      if (playlist) {
        for (const topic of ["playlist", "watch-settings"] as const) {
          subscriptions.push(client.subscribe(`/topic/rooms/${roomId}/${topic}`, frame => {
            playlist.receive(topic, frame.body);
            // Deletion/OFF can also stop playback; recover even if its separate event is lost.
            try {
              const event = JSON.parse(frame.body);
              if (event?.roomId === roomId && ((topic === "playlist" && event.type === "PLAYLIST_CHANGED") ||
                (topic === "watch-settings" && event.type === "WATCH_SETTINGS_CHANGED" && typeof event.watchEnabled === "boolean"))) { void playback?.refresh(); void autoPlayback?.refresh(); }
            } catch { /* Ignore malformed cross-topic invalidation. */ }
          }));
        }
      }
      if (playback || autoPlayback) subscriptions.push(client.subscribe(`/topic/rooms/${roomId}/playback`, frame => {
        playback?.receive(frame.body);
        try {
          const event = JSON.parse(frame.body);
          if (event?.roomId === roomId && event.type === "PLAYBACK_CHANGED" &&
            Number.isSafeInteger(event.revision) && event.revision >= 0) void autoPlayback?.refresh();
        } catch { /* Ignore invalid frames. */ }
      }));
      if (autoPlayback) subscriptions.push(client.subscribe(`/topic/rooms/${roomId}/auto-playback`, frame => {
        autoPlayback.receive(frame.body);
        try {
          const event = JSON.parse(frame.body);
          if (event?.roomId === roomId && event.type === "AUTO_PLAYBACK_SETTINGS_CHANGED") {
            void playback?.refresh();
            void playlist?.refresh();
          }
        } catch { /* Ignore invalid frames. */ }
      }));
      autoPlayback?.start();
      playback?.start();
      playlist?.start();
      presence?.start();
      studyStatus?.start();
      ready = true;
      callbacks.status("connected");
    },
    onStompError: () => fail("채팅 권한 또는 요청 처리 오류입니다. 로그인과 소속 방을 다시 확인해 주세요.", true),
    onWebSocketError: () => fail("채팅 연결에 실패했습니다. 네트워크와 로그인 상태를 확인해 주세요.", true),
    onWebSocketClose: () => {
      if (stopped) return;
      callbacks.status("disconnected", "연결이 끊겼습니다. 로그인과 소속을 재확인합니다.", true);
      void stop();
    },
  });
  void closing.then(async () => {
    if (stopped) return;
    callbacks.status("connecting");
    try {
      if (!await dependencies.authorize(abort.signal)) {
        fail("현재 로그인 계정과 소속 방을 확인할 수 없습니다. 상단에서 상태를 새로 확인해 주세요.");
        return;
      }
      if (!stopped) client.activate();
    } catch {
      fail("채팅 연결 전에 소속 방을 확인하지 못했습니다. 다시 시도해 주세요.");
    }
  });
  return {
    send(value: string) {
      if (stopped || !ready || !client.connected) throw new Error("채팅 서버 연결 후 전송할 수 있습니다.");
      client.publish({ destination: `/app/rooms/${roomId}/chat.send`, body: JSON.stringify({ content: chatContent(value) }), headers: { "content-type": "application/json" } });
    },
    sendReaction(targetMemberId: string, emoji: ReactionEmoji) {
      if (stopped || !ready || !client.connected || targetMemberId === memberId || !REACTION_EMOJIS.includes(emoji)) return;
      client.publish({ destination: `/app/rooms/${roomId}/reaction.send`, body: JSON.stringify({ targetMemberId, emoji }), headers: { "content-type": "application/json" } });
    },
    refreshPlayback: () => playback?.refresh(),
    applyPlayback: (snapshot: PlaybackSnapshot) => playback?.apply(snapshot),
    refreshAutoPlayback: () => autoPlayback?.refresh(),
    applyAutoPlayback: (snapshot: AutoPlaybackSnapshot) => autoPlayback?.apply(snapshot),
    changeAutoPlayback: (action: AutoPlaybackAction) => {
      if (stopped || !ready || !client.connected || !autoPlayback) {
        return Promise.reject(new Error("자동재생 서버 연결 후 조작할 수 있습니다."));
      }
      return autoPlayback.execute(action);
    },
    refreshPlaylist: () => playlist?.refresh(),
    refreshPresence: () => presence?.refresh(),
    refreshStudyStatus: () => studyStatus?.refresh(true),
    disconnect: stop,
  };
}





