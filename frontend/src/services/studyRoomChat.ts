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
export function parseChat(body: string, roomId: number): ChatMessage {
  const m = JSON.parse(body);
  if (!m || !Number.isSafeInteger(m.id) || m.id <= 0 || m.roomId !== roomId ||
    typeof m.senderId !== "string" || typeof m.senderName !== "string" ||
    typeof m.content !== "string" || typeof m.createdAt !== "string" || !Number.isFinite(Date.parse(m.createdAt))) {
    throw new Error("채팅 응답을 확인하지 못했습니다.");
  }
  return m;
}
export function appendChat(messages: ChatMessage[], message: ChatMessage) {
  return messages.some(m => m.id === message.id) ? messages : [...messages, message].sort((a, b) => a.id - b.id);
}
export const chatTime = (date: string) => new Intl.DateTimeFormat("ko-KR", {
  timeZone: "Asia/Seoul", month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit",
}).format(new Date(date));

let closing: Promise<void> = Promise.resolve();
export function createChat(roomId: number, memberId: string, callbacks: {
  message: (message: ChatMessage) => void;
  presence?: (state: PresenceState) => void;
  studyStatus?: (state: RoomStudyStatusState) => void;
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
  const stop = () => {
    if (stopped) return closing;
    stopped = true; ready = false; abort.abort(); presence?.dispose(); studyStatus?.dispose();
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
      if (presence) subscriptions.push(client.subscribe(`/topic/rooms/${roomId}/presence`, frame => presence.receive(frame.body)));
      if (studyStatus) subscriptions.push(client.subscribe(`/topic/rooms/${roomId}/study-status`, frame => studyStatus.receive(frame.body)));
      subscriptions.push(client.subscribe(`/topic/rooms/${roomId}/chat`, frame => {
        if (stopped) return;
        try { callbacks.message(parseChat(frame.body, roomId)); }
        catch { fail("수신 메시지를 확인하지 못했습니다. 다시 연결해 주세요."); }
      }));
      presence?.start();
      studyStatus?.start();
      ready = true;
      callbacks.status("connected");
    },
    onStompError: () => fail("채팅 권한 또는 요청 처리 오류입니다. 로그인과 소속 방을 다시 확인해 주세요."),
    onWebSocketError: () => fail("채팅 연결에 실패했습니다. 네트워크와 로그인 상태를 확인해 주세요."),
    onWebSocketClose: event => {
      if (stopped) return;
      callbacks.status("disconnected", "연결이 끊겼습니다. 다시 연결하면 로그인과 소속을 재확인합니다.", event.code !== 1008 && event.code !== 1000);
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
    refreshPresence: () => presence?.refresh(),
    refreshStudyStatus: () => studyStatus?.refresh(),
    disconnect: stop,
  };
}





