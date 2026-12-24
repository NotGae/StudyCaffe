import { RoomBanSettings } from "../components/RoomBanSettings";
import { RoomJoinDialog } from "../components/RoomJoinDialog";
import { RoomAccessSettings } from "../components/RoomAccessSettings";
import { RoomVisibilityBadge } from "../components/RoomVisibilityBadge";
import { useRef, useState } from "react";
import { RoomChat } from "../components/RoomChat";
import { Link, useLoaderData, useNavigate, useRevalidator, useRouteLoaderData } from "react-router-dom";
import type { RootData } from "../services/myStudyRoom";
import { isGuestMember } from "../services/auth";
import { ApiError } from "../services/api";
import { requiresRoomPassword, rooms } from "../services/studyRooms";
import type { StudyRoom } from "../services/studyRooms";
import { exitStudyRoom, roomActionFeedback, roomJoinFeedback } from "../services/roomActions";
import type { RoomActionFeedback } from "../services/roomActions";
import { RoomForm } from "../components/RoomForm";
import { RoomActionError, RoomMembershipPolicy } from "../components/RoomMembershipPolicy";
import { ConfirmDialog } from "../components/ConfirmDialog";
import { FocusTimerPanel } from "../features/study/FocusTimerPanel";
export default function RoomPage() {
  const room = useLoaderData() as StudyRoom;
  const root = useRouteLoaderData("root") as RootData;
  return <RoomDetail key={`${room.id}:${root.member?.id ?? root.authStatus}`} room={room} root={root}/>;
}
function RoomDetail({ room: loadedRoom, root }: { room: StudyRoom; root: RootData }) {
  const [updatedRoom, setUpdatedRoom] = useState<{ source: StudyRoom; value: StudyRoom } | null>(null);
  const room = updatedRoom?.source === loadedRoom ? updatedRoom.value : loadedRoom;
  const { member, authStatus, membership } = root;
  const navigate = useNavigate(); const revalidator = useRevalidator();
  const locked = useRef(false);
  const [pending, setPending] = useState(false);
  const [joining, setJoining] = useState(false);
  const [editing, setEditing] = useState(false);
  const [exitAction, setExitAction] = useState<"leave" | "close" | null>(null);
  const [guestNickname, setGuestNickname] = useState("");
  const [guestPassword, setGuestPassword] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState<RoomActionFeedback | null>(null);
  const guest = isGuestMember(member);
  const joined = membership.status === "ready" && membership.roomId === room.id;
  const canJoin = membership.status === "ready" && membership.roomId === null;
  const owner = authStatus === "authenticated" && member?.id === room.ownerId;
  const busy = pending || revalidator.state === "loading";
  const showJoinDialog = joining && canJoin && room.status === "ACTIVE" && room.memberCount < room.capacity && authStatus === "authenticated";
  async function mutate(action: () => Promise<unknown>, success: string, exited = false, joinAttempt = false) {
    if (locked.current || busy || authStatus !== "authenticated" || membership.status !== "ready") return;
    locked.current = true; setPending(true); setError(null); setMessage("");
    try {
      await action(); setEditing(false); setExitAction(null); setJoining(false);
      if (exited) { window.dispatchEvent(new Event("chat-disconnect")); await navigate("/study-rooms?roomExit=success", { replace: true }); }
      else { setMessage(success); await revalidator.revalidate(); }
    } catch (err) {
      setError(joinAttempt ? roomJoinFeedback(err, requiresRoomPassword(room), room.id) : roomActionFeedback(err, room.id));
      if (err instanceof ApiError && [401, 403, 409].includes(err.status)) await revalidator.revalidate();
    } finally { locked.current = false; setPending(false); }
  }
  async function join(password?: string) {
    if (!canJoin || room.status !== "ACTIVE" || room.memberCount >= room.capacity) return;
    await mutate(() => rooms.join(room.id, requiresRoomPassword(room) ? password : undefined), "가입이 완료되었습니다. 이제 집중을 시작해 보세요.", false, true);
  }
  async function joinAsGuest(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (locked.current || busy || authStatus !== "anonymous" || !room.allowGuests || room.status !== "ACTIVE" || room.memberCount >= room.capacity) return;
    const trimmed = guestNickname.trim();
    if (!trimmed) { setError({ message: "게스트 닉네임을 입력해 주세요." }); return; }
    locked.current = true; setPending(true); setError(null); setMessage("");
    try {
      await rooms.guestJoin(room.id, trimmed, requiresRoomPassword(room) ? guestPassword : undefined);
      setGuestNickname(""); setGuestPassword("");
      setMessage("게스트로 입장했습니다. 채팅과 유튜브 같이 보기를 이용할 수 있어요.");
      await revalidator.revalidate();
    } catch (err) {
      setError(roomJoinFeedback(err, requiresRoomPassword(room), room.id));
    } finally { locked.current = false; setPending(false); }
  }
  return <section className="room-page"><Link className="room-back" to="/study-rooms">← 방 화면에서 나가기 <span>(가입 유지)</span></Link>
    <header className="room-header"><div><p className="eyebrow">YOUR STUDY SPACE</p><h1>{room.name}</h1><div className="room-header-meta"><RoomVisibilityBadge room={room}/>{room.allowGuests && <span className="badge text-bg-info">게스트 허용</span>}{room.category && <span className="room-category-tag">#{room.category}</span>}<span>{room.status === "ACTIVE" ? "운영 중" : "폐쇄된 방"}</span><span>가입 {room.memberCount} / {room.capacity}명</span>{owner && <span>내가 방장</span>}</div><p>{room.description || "각자의 목표에 조용히 집중하는 공간이에요."}</p></div>
      {authStatus === "authenticated" && (joined || owner) && room.status === "ACTIVE" && <div className="room-header-actions">{owner ? <><button className="btn btn-sm btn-outline-secondary" disabled={busy} onClick={() => setEditing(!editing)}>{editing ? "수정 취소" : "방 설정"}</button><button className="btn btn-sm btn-outline-danger" disabled={busy || room.memberCount > 1} onClick={() => { setError(null); setExitAction("close"); }}>방 폐쇄</button></> : <button className="btn btn-sm btn-outline-secondary" disabled={busy} onClick={() => { setError(null); setExitAction("leave"); }}>{guest ? "게스트 퇴장" : "방 탈퇴"}</button>}</div>}
    </header>
    {room.notice && <div className="room-notice-banner" role="note"><span className="room-notice-label">방장 공지</span><span>{room.notice}</span></div>}
    {!exitAction && !showJoinDialog && <RoomActionError feedback={error}/>}{message && <p role="status" className="alert alert-success">{message}</p>}
    {owner && room.memberCount > 1 && <p className="small text-body-secondary">방 폐쇄는 다른 회원이 모두 나간 후 가능합니다.</p>}
    {owner && editing && room.status === "ACTIVE" && <section className="card p-4 mb-4"><h2 className="h5">방 설정</h2><RoomForm key={`${room.name}:${room.description}:${room.category ?? ""}:${room.notice ?? ""}:${room.allowGuests ? 1 : 0}`} room={room} pending={busy} onSubmit={input => mutate(() => rooms.update(room.id, input), "방 정보를 수정했습니다.")}/>
      <RoomAccessSettings room={room} pending={busy} onPending={setPending} onChanged={async (updated, success) => {
        if (updated) setUpdatedRoom({ source: loadedRoom, value: updated });
        setError(null); setMessage(success);
        await revalidator.revalidate();
      }}/>
      {joined && member && <RoomBanSettings roomId={room.id} ownerId={room.ownerId} memberId={member.id}/>}
    </section>}
    {room.status === "CLOSED" ? <div className="empty-state"><h2>운영이 종료된 공간입니다</h2><p>새로운 스터디룸에서 집중을 이어가세요.</p><Link className="btn btn-primary" to="/study-rooms">스터디룸 찾아보기</Link></div> : authStatus === "authenticated" && joined && member ? <RoomChat roomId={room.id} memberId={member.id} ownerId={room.ownerId} timer={guest ? null : <FocusTimerPanel roomId={room.id}/>}/> : <section className="card p-4"><p className="eyebrow">WELCOME TO YOUR QUIET CORNER</p><h2>함께 집중할 준비가 되셨나요?</h2><p className="text-body-secondary">방에 가입하면 이곳에서 공부 타이머와 실시간 채팅을 사용할 수 있어요.</p><RoomMembershipPolicy/>
      {authStatus === "anonymous" ? (
        <div className="d-grid gap-3">
          <Link className="btn btn-primary align-self-start" to="/login">로그인하고 참여하기</Link>
          {room.allowGuests && (
            <form onSubmit={e => void joinAsGuest(e)} className="border-top pt-3 d-grid gap-2" style={{ maxWidth: 420 }}>
              <h3 className="h6 mb-0">게스트로 바로 입장</h3>
              <p className="small text-body-secondary mb-1">로그인 없이 채팅과 유튜브 같이 보기에 참여할 수 있습니다. (공부 타이머 제외)</p>
              <label className="form-label small mb-0">
                게스트 닉네임 (최대 20자)
                <input
                  type="text"
                  className="form-control form-control-sm mt-1"
                  maxLength={20}
                  required
                  disabled={busy || room.memberCount >= room.capacity}
                  value={guestNickname}
                  placeholder="예: 열공게스트"
                  onChange={e => setGuestNickname(e.target.value)}
                />
              </label>
              {requiresRoomPassword(room) && (
                <label className="form-label small mb-0">
                  방 비밀번호
                  <input
                    type="password"
                    className="form-control form-control-sm mt-1"
                    required
                    disabled={busy || room.memberCount >= room.capacity}
                    value={guestPassword}
                    onChange={e => setGuestPassword(e.target.value)}
                  />
                </label>
              )}
              <button
                type="submit"
                className="btn btn-outline-primary btn-sm align-self-start"
                disabled={busy || room.memberCount >= room.capacity || !guestNickname.trim()}
              >
                {pending ? "입장 중…" : room.memberCount >= room.capacity ? "정원 마감" : "게스트로 입장하기"}
              </button>
            </form>
          )}
        </div>
      ) : authStatus === "unavailable" || membership.status !== "ready" ? <div role="alert">로그인 또는 소속 정보를 확인하지 못했습니다. <button className="btn btn-outline-secondary" onClick={() => void revalidator.revalidate()}>다시 확인</button></div> : canJoin ? <button className="btn btn-primary align-self-start" disabled={busy || room.memberCount >= room.capacity} onClick={() => { if (requiresRoomPassword(room)) { setError(null); setJoining(true); } else void join(); }}>{pending ? "가입 중…" : room.memberCount >= room.capacity ? "정원 마감" : "이 방에 가입하기"}</button> : <Link className="btn btn-primary align-self-start" to={`/study-rooms/${membership.roomId}`}>참여 중인 내 방으로 이동</Link>}
    </section>}
    {showJoinDialog && <RoomJoinDialog pending={busy} feedback={error} onClose={() => { setJoining(false); setError(null); }} onSubmit={join}/>}
    {exitAction && <ConfirmDialog title={exitAction === "close" ? "이 방을 폐쇄할까요?" : guest ? "게스트로 퇴장할까요?" : "이 방에서 탈퇴할까요?"} confirmLabel={exitAction === "close" ? "방 폐쇄" : guest ? "게스트 퇴장" : "탈퇴하기"} danger pending={busy} onClose={() => setExitAction(null)} onConfirm={() => void mutate(() => exitStudyRoom(room.id, exitAction), "", true)}>
      <p>{exitAction === "close" ? "폐쇄하면 기존 링크로 입장할 수 없습니다. 다른 회원이 모두 나가고 자신의 공부를 종료해야 합니다." : guest ? "퇴장하면 게스트 세션이 즉시 종료되며 다시 입장할 때 닉네임을 새로 입력해야 합니다." : "탈퇴하면 이 방의 채팅과 공부 기능을 사용할 수 없습니다. 진행 중이거나 일시정지한 공부를 먼저 종료해 주세요."}</p><RoomActionError feedback={error}/>
    </ConfirmDialog>}
  </section>;
}
