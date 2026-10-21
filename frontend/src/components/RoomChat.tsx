import { useEffect, useLayoutEffect, useRef, useState } from "react";
import type { ReactNode } from "react";
import { useRevalidator } from "react-router-dom";
import { chatContent, chatTime, createChat } from "../services/studyRoomChat";
import type { ChatStatus } from "../services/studyRoomChat";
import { createChatHistory, mergeChatMessages } from "../services/studyRoomChatHistory";
import type { HistoryState } from "../services/studyRoomChatHistory";
import type { PresenceState } from "../services/studyRoomPresence";
import { RoomWorldViewport } from "./RoomWorldViewport";
import { emptyRoomStudyStatus } from "../services/roomStudyStatus";
import { detectRoomCapabilities } from "../services/roomCapabilities";
import type { RoomCapabilities } from "../services/roomCapabilities";
type Props = { roomId: number; memberId: string; memberName?: string; timer: ReactNode };
export function RoomChat(props: Props) { return <RoomChatSession key={`${props.roomId}:${props.memberId}`} {...props}/>; }
function RoomChatSession({ roomId, memberId, memberName, timer }: Props) {
  const { revalidate } = useRevalidator();
  const [capabilities, setCapabilities] = useState<RoomCapabilities | null>(null);
  const [capError, setCapError] = useState("");
  const [capAttempt, setCapAttempt] = useState(0);
  const [history, setHistory] = useState<HistoryState>({ messages: [], loading: false, initialized: false, hasNext: false, error: "" });
  const { messages } = history;
  const [presence, setPresence] = useState<PresenceState>({ snapshot: null, loading: false, error: "" });
  const [studyStatus, setStudyStatus] = useState(emptyRoomStudyStatus);
  const historyConnection = useRef<ReturnType<typeof createChatHistory> | null>(null);
  const anchor = useRef<{ id: string; top: number } | null>(null);
  const [status, setStatus] = useState<ChatStatus>("connecting");
  const [notice, setNotice] = useState("");
  const [draft, setDraft] = useState("");
  const [attempt, setAttempt] = useState(0);
  const [showChat, setShowChat] = useState(true);
  const [unread, setUnread] = useState(0);
  const [sending, setSending] = useState(false);
  const awaitingEcho = useRef<string | null>(null);
  const echoTimeout = useRef<ReturnType<typeof setTimeout> | undefined>(undefined);
  const reconnectCount = useRef(0);
  const seen = useRef(new Set<number>());
  const connection = useRef<ReturnType<typeof createChat> | null>(null);
  const list = useRef<HTMLDivElement>(null);
  const follow = useRef(true);
  useEffect(() => {
    const abort = new AbortController();
    void detectRoomCapabilities(roomId, abort.signal).then(result => {
      if (!abort.signal.aborted) { setCapabilities(result); setCapError(""); }
    }).catch(error => { if (!abort.signal.aborted) { setCapError(error instanceof Error ? error.message : "기능을 확인하지 못했습니다."); void revalidate(); } });
    return () => abort.abort();
  }, [roomId, capAttempt, revalidate]);
  useEffect(() => {
    if (!capabilities) return;
    let active = true;
    let retry: ReturnType<typeof setTimeout> | undefined;
    const records = createChatHistory(roomId, (next, older) => {
      if (!active) return;
      if (older && list.current) {
        const container = list.current;
        const visible = [...container.querySelectorAll<HTMLElement>("[data-message-id]")].find(el => el.getBoundingClientRect().bottom > container.getBoundingClientRect().top);
        if (visible) anchor.current = { id: visible.dataset.messageId!, top: visible.getBoundingClientRect().top };
      }
      for (const message of next.messages) seen.current.add(message.id);
      setHistory(current => ({ ...next, messages: mergeChatMessages(current.messages, next.messages) }));
    }, () => {
      void chat.disconnect(); setStatus("error"); setNotice("로그인과 현재 활성 방 소속을 확인해 주세요.");
      setHistory({ messages: [], loading: false, initialized: false, hasNext: false, error: "" }); void revalidate();
    }, capabilities.history ? undefined : async () => ({ messages: [], hasNext: false, nextCursor: null }));
    historyConnection.current = records;
    const chat = createChat(roomId, memberId, {
      message: message => {
        if (!seen.current.has(message.id) && !follow.current) setUnread(n => n + 1);
        if (message.senderId === memberId && message.content === awaitingEcho.current) {
          clearTimeout(echoTimeout.current); awaitingEcho.current = null; setSending(false); setNotice("");
        }
        records.receive(message);
      },
      presence: capabilities.presence ? next => { if (active) setPresence(next); } : undefined,
      studyStatus: capabilities.studyStatus ? next => { if (active) setStudyStatus(next); } : undefined,
      status: (next, reason, retryable) => {
        if (!active) return;
        setStatus(next); setNotice(reason ?? "");
        if (next === "connected") { void records.load(); window.dispatchEvent(new Event("study-session-changed")); }
        if (next === "error" || next === "disconnected") {
          clearTimeout(echoTimeout.current);
          awaitingEcho.current = null;
          setSending(false);
          void revalidate();
          if (retryable && reconnectCount.current < 3) {
            const delay = 2000 * 2 ** reconnectCount.current++;
            setNotice(`${reason ?? "연결이 끊겼습니다."} ${delay / 1000}초 후 다시 연결합니다.`);
            retry = setTimeout(() => { if (active) setAttempt(n => n + 1); }, delay);
          }
        }
      },
    });
    connection.current = chat;
    const disconnect = () => {
      clearTimeout(retry); records.dispose(); void chat.disconnect(); clearTimeout(echoTimeout.current); awaitingEcho.current = null; setSending(false);
      setHistory({ messages: [], loading: false, initialized: false, hasNext: false, error: "" });
      setDraft(""); setStatus("disconnected"); setNotice("연결을 종료했습니다. 다시 연결하려면 로그인과 소속을 확인해 주세요.");
    };
    window.addEventListener("chat-disconnect", disconnect); window.addEventListener("auth-expired", disconnect); window.addEventListener("pagehide", disconnect);
    const sync = () => { if (document.visibilityState === "visible") { void chat.refreshPresence(); void chat.refreshStudyStatus(); } };
    document.addEventListener("visibilitychange", sync); window.addEventListener("study-session-changed", sync);
    return () => {
      active = false; clearTimeout(retry); clearTimeout(echoTimeout.current); records.dispose(); historyConnection.current = null; anchor.current = null;
      window.removeEventListener("chat-disconnect", disconnect); window.removeEventListener("auth-expired", disconnect); window.removeEventListener("pagehide", disconnect);
      document.removeEventListener("visibilitychange", sync); window.removeEventListener("study-session-changed", sync);
      connection.current = null; void chat.disconnect();
    };
  }, [roomId, memberId, attempt, revalidate, capabilities]);
  useLayoutEffect(() => {
    if (anchor.current && list.current) {
      const el = list.current.querySelector<HTMLElement>(`[data-message-id="${anchor.current.id}"]`);
      if (el) list.current.scrollTop += el.getBoundingClientRect().top - anchor.current.top;
      anchor.current = null;
    } else if (follow.current && list.current) list.current.scrollTop = list.current.scrollHeight;
  }, [messages, showChat]);
  let valid = false; try { chatContent(draft); valid = true; } catch { /* Validation feedback is in the composer. */ }
  function send(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault(); if (awaitingEcho.current || status !== "connected") return;
    try {
      if (!connection.current) throw new Error("채팅 연결을 확인해 주세요.");
      const content = chatContent(draft); awaitingEcho.current = content; setSending(true);
      connection.current.send(draft); setDraft(""); setNotice("서버 수신을 확인하고 있어요.");
      echoTimeout.current = setTimeout(() => { awaitingEcho.current = null; setSending(false); setNotice("수신을 확인하지 못했습니다. 메시지 목록을 확인해 주세요. 자동 재전송하지 않습니다."); }, 8000);
    } catch (error) { awaitingEcho.current = null; setSending(false); setNotice(error instanceof Error ? error.message : "전송에 실패했습니다."); }
  }
  return <><div className="room-view-switch"><button className="btn btn-sm btn-outline-secondary" aria-expanded={showChat} aria-controls="room-chat-panel" onClick={() => { setShowChat(v => !v); follow.current = false; }}>{showChat ? "채팅 접고 집중하기" : `채팅 열기${unread ? ` (${unread})` : ""}`}</button></div>
    <div className={`room-workspace ${!showChat ? "room-chat-hidden" : ""}`}><div className="room-main-column">
      <RoomWorldViewport roomId={roomId} presence={presence} memberStudyStatuses={studyStatus} currentMemberId={memberId} currentMemberName={memberName} connected={status === "connected"} enabled={!!capabilities?.presence} refresh={() => { void connection.current?.refreshPresence(); void connection.current?.refreshStudyStatus(); }}/>
      {timer}
    </div><section className="chat-panel" id="room-chat-panel" aria-label="스터디룸 채팅" hidden={!showChat}>
      <div className="chat-heading"><h2>함께 나누는 이야기</h2><span role="status" className="connection-status">{{ connecting: "연결 확인 중", connected: "● 연결됨", disconnected: "연결 끊김", error: "연결 오류" }[status]}</span></div>
      {capError && <p role="alert" className="small text-danger">{capError}<button className="btn btn-sm btn-outline-secondary" onClick={() => setCapAttempt(n => n + 1)}>다시 확인</button></p>}
      {capabilities && !capabilities.history && <p className="chat-help">이전 기록 준비 중 · 연결 후 받은 메시지를 표시합니다.</p>}
      {capabilities && !capabilities.studyStatus && <p className="chat-help">다른 회원의 공부 상태는 준비 중입니다.</p>}
      {history.loading && <p role="status" className="chat-help">기록 불러오는 중…</p>}
      {history.error && <p role="alert" className="small text-danger">{history.error}</p>}
      {capabilities?.history && status === "connected" && !history.loading && (history.error || history.hasNext) && <button className="btn btn-sm btn-outline-secondary" onClick={() => void historyConnection.current?.load()}>{history.error ? "기록 다시 불러오기" : "이전 메시지 더 보기"}</button>}
      <div ref={list} role="log" aria-label="채팅 메시지" aria-live={history.loading ? "off" : "polite"} aria-relevant="additions" tabIndex={0} className="chat-log" onScroll={() => {
        const el = list.current; if (el) { follow.current = el.scrollHeight - el.scrollTop - el.clientHeight < 48; if (follow.current) setUnread(0);
          if (el.scrollTop < 48 && capabilities?.history && history.initialized && !history.error && status === "connected") void historyConnection.current?.load(); }
      }}>
        {history.initialized && messages.length === 0 && <div className="empty-state"><p>조용한 응원 한마디,<br/>첫 메시지를 남겨보세요.</p></div>}
        {messages.map(message => <article key={message.id} data-message-id={message.id} className={`chat-message ${message.senderId === memberId ? "mine" : ""}`}><div className="chat-message-meta"><strong>{message.senderName}{message.senderId === memberId && " (나)"}</strong><time dateTime={message.createdAt}>{chatTime(message.createdAt)}</time></div><p>{message.content}</p></article>)}
      </div>
      {unread > 0 && <button className="btn btn-outline-primary chat-unread mb-2" onClick={() => { follow.current = true; if (list.current) list.current.scrollTop = list.current.scrollHeight; setUnread(0); }}>새 메시지 {unread}개 ↓</button>}
      {notice && <p role="status" className="chat-help">{notice}</p>}
      {(status === "error" || status === "disconnected") && <button className="btn btn-outline-primary mb-3" onClick={() => { reconnectCount.current = 0; setSending(false); awaitingEcho.current = null; setStatus("connecting"); setNotice(""); setAttempt(n => n + 1); }}>소속 확인 후 다시 연결</button>}
      <form onSubmit={send} className="chat-composer"><label className="form-label" htmlFor="chat-content">메시지</label><textarea id="chat-content" className="form-control" rows={2} maxLength={500} value={draft} placeholder="따뜻한 응원을 남겨보세요" onChange={e => setDraft(e.target.value)} onKeyDown={e => { if (e.key === "Enter" && !e.shiftKey && !e.nativeEvent.isComposing && e.keyCode !== 229) { e.preventDefault(); if (valid && !sending) e.currentTarget.form?.requestSubmit(); } }} disabled={status !== "connected"} aria-describedby="chat-length"/>
        <div className="d-flex justify-content-between align-items-center mt-2 gap-2"><span id="chat-length" className="chat-help">{draft.length} / 500<br/>Shift+Enter 줄바꿈 · 시간 KST</span><button className="btn btn-primary" disabled={status !== "connected" || !valid || sending}>{sending ? "확인 중…" : "보내기 ↑"}</button></div>
      </form>
    </section></div></>;
}
