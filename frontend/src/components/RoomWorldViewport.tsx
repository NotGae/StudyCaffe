import type { RoomStudyStatusState } from "../services/roomStudyStatus";
import type { PresenceState } from "../services/studyRoomPresence";
import { MemberStudyStatus } from "./RoomPresence";
export function RoomWorldViewport({ roomId, presence, memberStudyStatuses, currentMemberId, currentMemberName, connected, enabled, refresh }: {
  roomId: number; presence: PresenceState; memberStudyStatuses: RoomStudyStatusState; currentMemberId: string; currentMemberName?: string; connected: boolean; enabled: boolean; refresh: () => void;
}) {
  const onlineMemberIds = connected ? presence.snapshot?.onlineMemberIds : undefined;
  return <section className="world-viewport" aria-label={`스터디룸 ${roomId} 멤버 공간`}><div className="world-heading"><h2>함께 집중하는 공간</h2><button className="btn btn-sm btn-outline-secondary" disabled={!enabled || !connected || presence.loading || memberStudyStatuses.loading} onClick={refresh}>상태 새로고침</button></div>
    <p className="world-subtitle">{!enabled ? "온라인 정보 준비 중 · 공부 타이머와 채팅은 이용할 수 있어요." : !connected ? "온라인 정보 연결 확인 중" : presence.error ? "온라인 상태 확인 불가 · 아래는 마지막 확인 정보입니다." : onlineMemberIds ? `온라인 ${onlineMemberIds.length}명 · 같은 계정의 여러 탭은 한 명으로 표시해요.` : "온라인 정보를 동기화하고 있어요…"}</p>
    {presence.error && <p role="alert" className="small text-danger">{presence.error}</p>}{memberStudyStatuses.error && <p role="alert" className="small text-danger">{memberStudyStatuses.error}</p>}
    {!onlineMemberIds ? <div className="empty-state"><span className="empty-symbol">◌</span><p>{enabled ? "연결되면 함께하는 회원이 여기에 나타나요." : "실시간 회원 정보가 아직 준비되지 않았어요."}</p></div> : onlineMemberIds.length === 0 ? <div className="empty-state"><p>현재 확인된 온라인 회원이 없습니다.</p></div> : <div className="member-grid">{onlineMemberIds.map(id => <article className="member-desk" key={id}><span className="avatar" aria-hidden="true">{id === currentMemberId ? (currentMemberName || "나").slice(0, 1) : id.slice(0, 1).toUpperCase()}</span><div className="member-name" title={id}>{id === currentMemberId ? `${currentMemberName || "회원"} (나)` : `회원 ${id.slice(0, 8)}`}</div><div className="member-online">● {presence.error ? "마지막 확인" : "온라인"}</div><MemberStudyStatus value={memberStudyStatuses.members.get(id)}/></article>)}</div>}
    <p className="world-footnote">각자의 자리에서, 각자의 속도로. · 온라인 상태와 공부 상태는 별도로 표시됩니다.</p>
  </section>;
}
