import { RoomPlayback } from "./RoomPlayback";
import { emptyPlayback } from "../services/roomPlayback";
import { emptyAutoPlayback } from "../services/roomAutoPlayback";
import { RoomPlaylist } from "./RoomPlaylist";
import { emptyPlaylist } from "../services/roomPlaylist";
import { useEffect, useLayoutEffect, useRef, useState } from "react";
import type { ReactNode } from "react";
import { useNavigate, useRevalidator } from "react-router-dom";
import { chatContent, chatTime, createChat } from "../services/studyRoomChat";
import type { ChatStatus, ReactionEmoji } from "../services/studyRoomChat";
import { createChatHistory } from "../services/studyRoomChatHistory";
import type { HistoryState } from "../services/studyRoomChatHistory";
import type { PresenceState } from "../services/studyRoomPresence";
import { ParticipantGrid } from "./ParticipantGrid";
import { RoomTodoPanel } from "./RoomTodoPanel";
import { createRoomRoster, emptyRoster } from "../services/roomParticipants";
import { createChatBubbles } from "../services/chatBubbles";
import type { ChatBubble } from "../services/chatBubbles";
import { emptyRoomStudyStatus } from "../services/roomStudyStatus";
import { detectRoomCapabilities } from "../services/roomCapabilities";
import { checkRoomMembership } from "../services/roomKick";
import { ApiError } from "../services/api";
import type { RoomCapabilities } from "../services/roomCapabilities";
type Props = { roomId: number; memberId: string; ownerId: string; timer: ReactNode };
export function RoomChat(props: Props) { return <RoomChatSession key={`${props.roomId}:${props.memberId}`} {...props}/>; }
function RoomChatSession({ roomId, memberId, ownerId, timer }: Props) {
  const { revalidate } = useRevalidator();
  const navigate = useNavigate();
  const [capabilities, setCapabilities] = useState<RoomCapabilities | null>(null);
  const [capError, setCapError] = useState("");
  const [capAttempt, setCapAttempt] = useState(0);
  const [capPending, setCapPending] = useState(true);
  const capInFlight = useRef(true);
  function retryCapabilities() {
    if (capInFlight.current) return;
    capInFlight.current = true;
    setCapPending(true);
    setCapAttempt(n => n + 1);
  }
  const [history, setHistory] = useState<HistoryState>({ messages: [], loading: false, initialized: false, hasNext: false, error: "" });
  const { messages } = history;
  const [presence, setPresence] = useState<PresenceState>({ snapshot: null, loading: false, error: "" });
  const [studyStatus, setStudyStatus] = useState(emptyRoomStudyStatus);
  const [roster, setRoster] = useState(emptyRoster);
  const [playlist, setPlaylist] = useState(emptyPlaylist);
  const [playback, setPlayback] = useState(emptyPlayback);
  const [autoPlayback, setAutoPlayback] = useState(emptyAutoPlayback);
  const [bubbles, setBubbles] = useState<Map<string, ChatBubble>>(() => new Map());
  const bubbleSeen = useRef(new Set<number>());
  const [reactions, setReactions] = useState<Map<string, { emoji: ReactionEmoji; id: number }>>(() => new Map());
  const reactionTimers = useRef(new Map<string, ReturnType<typeof setTimeout>>());
  const reactionSeq = useRef(0);
  const rosterConnection = useRef<ReturnType<typeof createRoomRoster> | null>(null);
  const historyConnection = useRef<ReturnType<typeof createChatHistory> | null>(null);
  const retainedMessages = useRef<HistoryState["messages"]>([]);
  const anchor = useRef<{ id: string; top: number } | null>(null);
  const [status, setStatus] = useState<ChatStatus>("connecting");
  const [notice, setNotice] = useState("");
  const [draft, setDraft] = useState("");
  const [attempt, setAttempt] = useState(0);
  const [showChat, setShowChat] = useState(true);
  const [zenMode, setZenMode] = useState(false);
  useEffect(() => {
    document.body.classList.toggle("zen-mode", zenMode);
    return () => { document.body.classList.remove("zen-mode"); };
  }, [zenMode]);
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
      capInFlight.current = true;

      void detectRoomCapabilities(roomId, abort.signal)
        .then(result => {
          if (abort.signal.aborted) return;

          setCapabilities(result);
          setCapError("");
        })
        .catch(error => {
          if (abort.signal.aborted) return;

          setCapabilities(null);

          const accessDenied =
            error instanceof ApiError &&
            [401, 403].includes(error.status);

          setCapError(
            accessDenied
              ? "방 접근 권한을 확인하지 못했습니다."
              : "방 기능을 확인하지 못했습니다. 다시 확인을 눌러 주세요."
          );

          if (accessDenied) {
            void revalidate();
          }
        })
        .finally(() => {
          if (abort.signal.aborted) return;
          capInFlight.current = false;
          setCapPending(false);
        });

      return () => abort.abort();
    }, [roomId, capAttempt, revalidate]);

  useEffect(() => {
    if (!capabilities) return;
    let active = true;
    const timers = reactionTimers.current;
    const membershipCheck = new AbortController();
    let checkingMembership = false;
    let retry: ReturnType<typeof setTimeout> | undefined;
    function handleStatus(next: ChatStatus, reason?: string, retryable = false) {
      if (!active) return;
      setStatus(next); setNotice(reason ?? "");
      // Never expose the previous socket's auto-playback snapshot on reconnect.
      if (next !== "connected") setAutoPlayback(emptyAutoPlayback());
      if (next === "connected") { reconnectCount.current = 0; profiles.start(); void records.load(); window.dispatchEvent(new Event("study-session-changed")); }
      if (next === "error" || next === "disconnected") {
        liveBubbles.clear(); profiles.dispose();
        clearTimeout(echoTimeout.current);
        awaitingEcho.current = null;
        setSending(false);
        clearTimeout(retry);
        if (checkingMembership) return;
        checkingMembership = true;
        setNotice("연결이 종료되어 소속 방을 확인하고 있습니다.");
        void checkRoomMembership(roomId, membershipCheck.signal).then(joined => {
          if (!active || membershipCheck.signal.aborted) return;
          if (!joined) {
            records.dispose();
            void navigate("/study-rooms?roomExit=revoked", { replace: true });
            return;
          }
          void revalidate();
          setNotice(reason ?? "연결이 끊겼습니다.");
          if (retryable && reconnectCount.current < 3) {
            const delay = 2000 * 2 ** reconnectCount.current++;
            setNotice(`${reason ?? "연결이 끊겼습니다."} ${delay / 1000}초 후 다시 연결합니다.`);
            retry = setTimeout(() => { if (active) setAttempt(n => n + 1); }, delay);
          }
        }).catch(error => {
          if (!active || membershipCheck.signal.aborted) return;
          if (error instanceof ApiError && error.status === 401) {
            records.dispose(); setDraft("");
            retainedMessages.current = [];
            setHistory({ messages: [], loading: false, initialized: false, hasNext: false, error: "" });
            setPlayback(emptyPlayback()); setPlaylist(emptyPlaylist());
            setNotice("로그인이 만료되었습니다. 다시 로그인해 주세요.");
            void revalidate();
          } else setNotice("소속 방을 확인하지 못해 자동 재연결을 중지했습니다. 다시 연결하여 확인해 주세요.");
        });
      }

    }
    const records = createChatHistory(roomId, (next, older) => {
      if (!active) return;
      if (older && list.current) {
        const container = list.current;
        const visible = [...container.querySelectorAll<HTMLElement>("[data-message-id]")].find(el => el.getBoundingClientRect().bottom > container.getBoundingClientRect().top);
        if (visible) anchor.current = { id: visible.dataset.messageId!, top: visible.getBoundingClientRect().top };
      }
      for (const message of next.messages) seen.current.add(message.id);
      while (seen.current.size > 1000) seen.current.delete(seen.current.values().next().value!);
      retainedMessages.current = next.messages;
      setHistory(next);
    }, () => {
      void chat.disconnect();
      handleStatus("error", "채팅 기록 조회 권한을 확인하지 못했습니다.", true);
    }, capabilities.history ? undefined : async () => ({ messages: [], hasNext: false, nextCursor: null }), retainedMessages.current);
    historyConnection.current = records;
    const liveBubbles = createChatBubbles(roomId, next => { if (active) setBubbles(next); }, bubbleSeen.current);
    const profiles = createRoomRoster(roomId, next => { if (active) setRoster(next); }, () => {
      void chat.disconnect();
      handleStatus("error", "참여자 조회 권한을 확인하지 못했습니다.", true);
    });
    rosterConnection.current = profiles;
    const chat = createChat(roomId, memberId, {
      playback: next => { if (active) setPlayback(next); },
      autoPlayback: next => { if (active) setAutoPlayback(next); },
      playlist: next => { if (active) setPlaylist(next); },
      refreshRoster: () => { if (active) void profiles.refresh(); },
      reaction: event => {
        if (!active) return;
        const seq = ++reactionSeq.current;
        const prevTimer = reactionTimers.current.get(event.targetMemberId);
        if (prevTimer) clearTimeout(prevTimer);
        setReactions(prev => {
          const next = new Map(prev);
          next.set(event.targetMemberId, { emoji: event.emoji, id: seq });
          return next;
        });
        const timer = setTimeout(() => {
          reactionTimers.current.delete(event.targetMemberId);
          setReactions(prev => {
            if (prev.get(event.targetMemberId)?.id !== seq) return prev;
            const next = new Map(prev);
            next.delete(event.targetMemberId);
            return next;
          });
        }, 3000);
        reactionTimers.current.set(event.targetMemberId, timer);
      },
      message: message => {
        if (!active) return;
        liveBubbles.receive(message);
        if (!seen.current.has(message.id) && !follow.current) setUnread(n => n + 1);
        if (message.senderId === memberId && message.content === awaitingEcho.current) {
          clearTimeout(echoTimeout.current); awaitingEcho.current = null; setSending(false); setNotice("");
        }
        records.receive(message);
      },
      presence: capabilities.presence ? next => { if (active) { setPresence(next); profiles.online(next.snapshot?.onlineMemberIds ?? []); } } : undefined,
      studyStatus: capabilities.studyStatus ? next => { if (active) setStudyStatus(next); } : undefined,
      status: handleStatus,
    });
    connection.current = chat;
    const disconnect = (event?: Event) => {
      membershipCheck.abort();
      liveBubbles.clear(); profiles.dispose();
      clearTimeout(retry); records.dispose(); void chat.disconnect(); clearTimeout(echoTimeout.current); awaitingEcho.current = null; setSending(false);
      retainedMessages.current = [];
      setHistory({ messages: [], loading: false, initialized: false, hasNext: false, error: "" });
      setDraft(""); setPlayback(emptyPlayback()); setPlaylist(emptyPlaylist()); setAutoPlayback(emptyAutoPlayback()); setStatus("disconnected"); setNotice(event?.type === "auth-expired" ? "로그인이 만료되었습니다. 다시 로그인해 주세요." : "연결을 종료했습니다. 다시 연결하려면 로그인과 소속을 확인해 주세요.");
    };
    window.addEventListener("chat-disconnect", disconnect); window.addEventListener("auth-expired", disconnect); window.addEventListener("pagehide", disconnect);
    const sync = () => { if (document.visibilityState === "visible") { void chat.refreshPresence(); void chat.refreshStudyStatus(); void profiles.refresh(); } };
    const restore = () => { liveBubbles.clear(); sync(); if (document.visibilityState === "visible") { void chat.refreshPlaylist(); void chat.refreshPlayback(); void chat.refreshAutoPlayback(); } };
    document.addEventListener("visibilitychange", restore); window.addEventListener("study-session-changed", sync);
    return () => {
      active = false; membershipCheck.abort();
      for (const t of timers.values()) clearTimeout(t);
      timers.clear();
      liveBubbles.dispose(); profiles.dispose(); rosterConnection.current = null;
      clearTimeout(retry); clearTimeout(echoTimeout.current); records.dispose(); historyConnection.current = null; anchor.current = null;
      window.removeEventListener("chat-disconnect", disconnect); window.removeEventListener("auth-expired", disconnect); window.removeEventListener("pagehide", disconnect);
      document.removeEventListener("visibilitychange", restore); window.removeEventListener("study-session-changed", sync);
      connection.current = null; void chat.disconnect();
    };
  }, [roomId, memberId, attempt, revalidate, capabilities, navigate]);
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
  return <><div className="room-view-switch">{!showChat && (status === "error" || status === "disconnected") && <span role="status" className="small text-danger">연결이 끊겼어요. 채팅을 열어 다시 연결해 주세요.</span>}<button type="button" className="btn btn-sm btn-outline-secondary" aria-pressed={zenMode} onClick={() => setZenMode(v => !v)}>{zenMode ? "집중 모드 종료" : "집중 모드"}</button>{!zenMode && <button className="btn btn-sm btn-outline-secondary" aria-expanded={showChat} aria-controls="room-chat-panel" onClick={() => { setShowChat(v => !v); follow.current = false; }}>{showChat ? "채팅 접기" : `채팅 열기${unread ? ` (${unread})` : ""}`}</button>}</div>
    <div className={`room-workspace ${!showChat || zenMode ? "room-chat-hidden" : ""} ${zenMode ? "room-zen" : ""}`}><div className="room-main-column">
      <ParticipantGrid roomId={roomId} ownerId={ownerId} myId={memberId} presence={presence} studyStatus={studyStatus} roster={roster} bubbles={bubbles} reactions={reactions} onReact={(targetId, emoji) => connection.current?.sendReaction(targetId, emoji)} connected={status === "connected"} enabled={!!capabilities?.presence} refresh={() => { void connection.current?.refreshPresence(); void connection.current?.refreshStudyStatus(); void rosterConnection.current?.refresh(); }}/>
      {timer}
      <RoomTodoPanel roomId={roomId}/>
      <RoomPlayback roomId={roomId} memberId={memberId} ownerId={ownerId} state={playback} playlist={playlist} autoPlayback={autoPlayback} connected={status === "connected"} apply={snapshot => connection.current?.applyPlayback(snapshot)} onAutoAction={action => connection.current?.changeAutoPlayback(action) ?? Promise.reject(new Error("자동재생 서버 연결을 확인해 주세요."))} refresh={() => { void connection.current?.refreshPlayback(); void connection.current?.refreshPlaylist(); void connection.current?.refreshAutoPlayback(); }}/>
      <RoomPlaylist roomId={roomId} memberId={memberId} ownerId={ownerId} state={playlist} autoPlayback={autoPlayback} playback={playback} connected={status === "connected"} onAutoAction={action => connection.current?.changeAutoPlayback(action) ?? Promise.reject(new Error("자동재생 서버 연결을 확인해 주세요."))} refresh={() => { void connection.current?.refreshPlaylist(); void connection.current?.refreshPlayback(); void connection.current?.refreshAutoPlayback(); }}/>
    </div><section className="chat-panel" id="room-chat-panel" aria-label="스터디룸 채팅" hidden={!showChat || zenMode}>
      <div className="chat-heading"><h2>채팅</h2><span role="status" className={`connection-status connection-${status}`}>{{ connecting: "연결 중", connected: "● 연결됨", disconnected: "연결 끊김", error: "연결 오류" }[status]}</span></div>
      {capError && <p role="alert" className="small text-danger">{capError}<button className="btn btn-sm btn-outline-secondary" disabled={capPending} onClick={retryCapabilities}>{capPending ? "확인 중…" : "다시 확인"}</button></p>}
      {history.loading && <p role="status" className="chat-help">기록 불러오는 중…</p>}
      {history.error && <p role="alert" className="small text-danger">{history.error}</p>}
      {capabilities?.history && status === "connected" && !history.loading && (history.error || history.hasNext) && <button className="btn btn-sm btn-outline-secondary" onClick={() => void historyConnection.current?.load()}>{history.error ? "기록 다시 불러오기" : "이전 메시지 더 보기"}</button>}
      <div ref={list} role="log" aria-label="채팅 메시지" aria-live={history.loading ? "off" : "polite"} aria-relevant="additions" tabIndex={0} className="chat-log" onScroll={() => {
        const el = list.current; if (el) { follow.current = el.scrollHeight - el.scrollTop - el.clientHeight < 48; if (follow.current) setUnread(0);
          if (el.scrollTop < 48 && capabilities?.history && history.initialized && !history.error && status === "connected") void historyConnection.current?.load(); }
      }}>
        {history.initialized && messages.length === 0 && <div className="empty-state"><p>조용한 응원 한마디,<br/>첫 메시지를 남겨보세요.</p></div>}
        {messages.map(message => <article key={message.id} data-message-id={message.id} className={`chat-message ${message.senderId === memberId ? "mine" : ""}`}><div className="chat-message-meta"><strong>{message.senderName}{roster.members.get(message.senderId)?.guest && <span className="badge text-bg-info ms-1">게스트</span>}{message.senderId === memberId && " (나)"}</strong><time dateTime={message.createdAt}>{chatTime(message.createdAt)}</time></div><p>{message.content}</p></article>)}
      </div>
      {unread > 0 && <button className="btn btn-outline-primary chat-unread mb-2" onClick={() => { follow.current = true; if (list.current) list.current.scrollTop = list.current.scrollHeight; setUnread(0); }}>새 메시지 {unread}개 ↓</button>}
      {notice && <p role="status" className="chat-help">{notice}</p>}
      {(status === "error" || status === "disconnected") && <button className="btn btn-outline-primary mb-3" onClick={() => { reconnectCount.current = 0; setSending(false); awaitingEcho.current = null; setStatus("connecting"); setNotice(""); setAttempt(n => n + 1); }}>소속 확인 후 다시 연결</button>}
      <form onSubmit={send} className="chat-composer"><label className="visually-hidden" htmlFor="chat-content">메시지</label><textarea id="chat-content" className="form-control" rows={2} maxLength={500} value={draft} placeholder={status === "connected" ? "메시지를 남겨보세요" : "연결 후 메시지를 보낼 수 있어요"} onChange={e => setDraft(e.target.value)} onKeyDown={e => { if (e.key === "Enter" && !e.shiftKey && !e.nativeEvent.isComposing && e.keyCode !== 229) { e.preventDefault(); if (valid && !sending) e.currentTarget.form?.requestSubmit(); } }} disabled={status !== "connected"} aria-describedby="chat-length chat-input-help"/>
        <span id="chat-input-help" className="visually-hidden">Enter로 전송, Shift+Enter로 줄바꿈. 표시 시각은 한국 시간입니다.</span>
        <div className="d-flex justify-content-between align-items-center mt-2 gap-2"><span id="chat-length" className="chat-help">{draft.length} / 500</span><button className="btn btn-primary" disabled={status !== "connected" || !valid || sending}>{sending ? "확인 중…" : "전송"}</button></div>
      </form>
      <details className="room-help chat-help"><summary>채팅 도움말</summary><div><p>Enter로 전송 · Shift+Enter로 줄바꿈. 시간은 한국 기준입니다.</p>
        {capabilities && !capabilities.history && <p>이전 기록을 지원하지 않아 연결 후 받은 메시지만 표시합니다.</p>}
        {capabilities && !capabilities.studyStatus && <p>다른 회원의 공부 상태를 표시하는 기능은 준비 중입니다.</p>}
      </div></details>
    </section></div></>;
}
