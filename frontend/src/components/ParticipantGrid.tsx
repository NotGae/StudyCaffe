import { useState } from "react";
import type { PresenceState } from "../services/studyRoomPresence";
import type { RoomStudyStatusState } from "../services/roomStudyStatus";
import { onlineParticipants } from "../services/roomParticipants";
import type { MemberProfile, RosterState } from "../services/roomParticipants";
import type { ChatBubble } from "../services/chatBubbles";
import { MemberStudyStatus } from "./RoomPresence";
import "./ParticipantGrid.css";
import { REACTION_EMOJIS } from "../services/studyRoomChat";
import type { ReactionEmoji } from "../services/studyRoomChat";
import { canKickMember } from "../services/roomKick";
import { RoomKickDialog } from "./RoomKickDialog";

function ProfileAvatar({ profile }: { profile?: MemberProfile }) {
  const [failedImage, setFailedImage] = useState<string | null>(null);
  const url = profile?.profileImage;
  const safeImage = url && /^https?:\/\//i.test(url) && failedImage !== url;
  return <span className="participant-avatar" aria-hidden="true">{safeImage
    ? <img src={url} alt="" loading="lazy" referrerPolicy="no-referrer" onError={() => setFailedImage(url)}/>
    : profile ? Array.from(profile.name.trim())[0] : "…"}</span>;
}
export function ParticipantGrid({ roomId, ownerId, myId, presence, studyStatus, roster, bubbles, reactions, onReact, connected, enabled, refresh }: {
  roomId: number; ownerId: string; myId: string; presence: PresenceState; studyStatus: RoomStudyStatusState;
  roster: RosterState; bubbles: Map<string, ChatBubble>; reactions?: Map<string, { emoji: ReactionEmoji; id: number }>;
  onReact?: (targetMemberId: string, emoji: ReactionEmoji) => void;
  connected: boolean; enabled: boolean; refresh: () => void;
}) {
  const [kickTarget, setKickTarget] = useState<MemberProfile | null>(null);
  const [moderationAction, setModerationAction] = useState<"kick" | "ban">("kick");
  const [kickMessage, setKickMessage] = useState("");
  const ids = connected ? presence.snapshot?.onlineMemberIds : undefined;
  const participants = onlineParticipants((ids ?? []).filter(id => !roster.initialized || roster.members.has(id)), roster.members, myId, ownerId);
  return <section className="participant-panel" aria-label={`스터디룸 ${roomId} 참여자`}>
    <div className="participant-heading"><h2>함께 집중하는 참여자</h2><button type="button" className="btn btn-sm btn-outline-secondary" disabled={!connected || presence.loading || studyStatus.loading || roster.loading} onClick={refresh}>상태 새로고침</button></div>
    {kickMessage && <p role="status">{kickMessage}</p>}
    {kickTarget && <RoomKickDialog action={moderationAction} roomId={roomId} myId={myId} ownerId={ownerId} target={kickTarget} onClose={() => setKickTarget(null)} onKicked={() => { setKickMessage(moderationAction === "ban" ? "참여자를 차단했습니다. 이 방에 재가입할 수 없습니다." : "참여자를 강퇴했습니다. 다시 가입할 수 있습니다."); refresh(); }}/>} 
    <p className="participant-summary" role="status">{!enabled ? "온라인 정보 준비 중" : !connected || !ids ? "접속자 확인 중" : `${presence.error ? "마지막 확인 온라인" : "온라인"} ${participants.length}명 · 같은 계정의 여러 탭은 한 명으로 표시해요.`}</p>
    {[presence.error, studyStatus.error, roster.error].filter(Boolean).map((error, index) => <p key={index} role="alert" className="small text-danger">{error}</p>)}
    {roster.loading && <p role="status" className="small">참여자 정보 불러오는 중…</p>}
    {!ids ? <div className="empty-state"><p>{connected ? "온라인 참여자 정보를 기다리고 있습니다." : "연결 후 참여자를 확인할 수 있습니다. 채팅 패널에서 연결 상태를 확인해 주세요."}</p></div> : !participants.length ? <div className="empty-state"><p>온라인 참여자가 없습니다</p></div> :
      <div className="participant-grid" tabIndex={0} aria-label="온라인 참여자 목록">{participants.map(person => {
        const bubble = bubbles.get(person.memberId);
        const reaction = reactions?.get(person.memberId);
        return <article className={`participant-card${person.isMe ? " is-me" : ""}`} key={person.memberId}>
          <div className="participant-bubble-slot" aria-hidden="true">{bubble && <div key={bubble.messageId} className="participant-bubble"><span>{bubble.content}</span></div>}</div>
          {reaction && <div key={reaction.id} className="participant-reaction-pop" aria-live="polite" aria-label={`응원 ${reaction.emoji}`}>{reaction.emoji}</div>}
          <ProfileAvatar profile={person.profile}/>
          <div className="participant-name">{person.profile?.name ?? "참여자 정보 불러오는 중"}</div>
          <div className="participant-badges">{person.isMe && <span className="badge text-bg-primary">나</span>}{person.isOwner && <span className="badge text-bg-secondary">방장</span>}{person.profile?.guest && <span className="badge text-bg-info">게스트</span>}</div>
          <div className="participant-online">● {presence.error ? "마지막 확인 온라인" : "온라인"}</div>
          {person.profile?.guest ? <div className="text-body-secondary small ms-3 mt-1">채팅 · 같이보기</div> : <MemberStudyStatus value={studyStatus.members.get(person.memberId)}/>}
          {!person.isMe && connected && onReact && <div className="participant-cheer-bar" role="group" aria-label={`${person.profile?.name ?? "참여자"} 응원하기`}>
            {REACTION_EMOJIS.map(emoji => <button key={emoji} type="button" className="participant-cheer-btn" title={`${emoji} 조용한 응원 보내기`} aria-label={`${emoji} 응원 보내기`} onClick={() => onReact(person.memberId, emoji)}>{emoji}</button>)}
          </div>}
          {person.profile && canKickMember(myId, ownerId, person.memberId) && <details className="participant-actions"><summary aria-label={`${person.profile.name} 더보기`}>더보기</summary><button type="button" className="btn btn-sm btn-outline-danger" disabled={!connected} onClick={event => { event.currentTarget.closest("details")?.removeAttribute("open"); setKickMessage(""); setModerationAction("kick"); setKickTarget(person.profile!); }}>강퇴</button><button type="button" className="btn btn-sm btn-outline-danger ms-2" disabled={!connected} onClick={event => { event.currentTarget.closest("details")?.removeAttribute("open"); setKickMessage(""); setModerationAction("ban"); setKickTarget(person.profile!); }}>차단 (밴)</button></details>}
        </article>;
      })}</div>}
    <p className="participant-footnote">온라인 상태와 공부 상태는 별도로 표시됩니다. 공부 시간은 서버 상태를 기준으로 표시합니다.</p>
  </section>;
}
