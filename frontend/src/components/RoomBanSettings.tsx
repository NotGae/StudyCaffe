import { useEffect, useRef, useState } from "react";
import { banFeedback, createRoomBanList, unbanRoomMember } from "../services/roomBans";
import type { BannedMember, BanListState } from "../services/roomBans";
import type { RoomActionFeedback } from "../services/roomActions";
import { RoomActionError } from "./RoomMembershipPolicy";
import { ConfirmDialog } from "./ConfirmDialog";

export function RoomBanSettings({ roomId, ownerId, memberId }: { roomId: number; ownerId: string; memberId: string }) {
  if (ownerId !== memberId) return null;
  return <BanSettings key={`${roomId}:${memberId}`} roomId={roomId}/>;
}
function BanSettings({ roomId }: { roomId: number }) {
  const [state, setState] = useState<BanListState>({ members: [], loading: true, error: "" });
  const [target, setTarget] = useState<BannedMember | null>(null);
  const [pending, setPending] = useState(false);
  const [feedback, setFeedback] = useState<RoomActionFeedback | null>(null);
  const [message, setMessage] = useState("");
  const locked = useRef(false);
  const controller = useRef<ReturnType<typeof createRoomBanList> | null>(null);
  useEffect(() => {
    const list = createRoomBanList(roomId, setState); controller.current = list;
    void list.refresh();
    const refresh = (event: Event) => { if ((event as CustomEvent<number>).detail === roomId) void list.refresh(); };
    window.addEventListener("room-ban-changed", refresh);
    return () => { controller.current = null; list.dispose(); window.removeEventListener("room-ban-changed", refresh); };
  }, [roomId]);
  async function submit() {
    if (!target || locked.current) return;
    locked.current = true; setPending(true); setFeedback(null); setMessage("");
    const current = controller.current;
    try {
      await unbanRoomMember(roomId, target.memberId);
      if (controller.current !== current) return;
      setTarget(null); setMessage("차단을 해제했습니다. 자동 가입되지 않으며 기존 가입 절차로 다시 가입해야 합니다.");
      void current?.refresh();
    } catch (error) { if (controller.current === current) setFeedback(banFeedback(error, roomId, "unban")); }
    finally { locked.current = false; if (controller.current === current) setPending(false); }
  }
  return <section className="border-top mt-4 pt-4" aria-label="차단 회원 관리">
    <div className="d-flex justify-content-between align-items-center gap-2"><h3 className="h5">차단 회원 관리</h3><button type="button" className="btn btn-sm btn-outline-secondary" disabled={pending || state.loading} onClick={() => void controller.current?.refresh()}>목록 새로고침</button></div>
    <p className="small text-body-secondary">차단된 회원은 이 방에 재가입할 수 없습니다. 차단 해제는 재가입만 허용합니다.</p>
    {message && <p role="status">{message}</p>}{state.error && <p role="alert" className="text-danger">{state.error}</p>}
    {state.loading ? <p role="status">차단 회원을 불러오는 중…</p> : !state.error && !state.members.length ? <p>차단된 회원이 없습니다.</p> : <ul className="list-unstyled">{state.members.map(member => <li key={member.memberId} className="d-flex flex-wrap justify-content-between align-items-center gap-2 py-2 border-bottom"><div className="text-break"><strong>{member.name}</strong><br/><time className="small text-body-secondary" dateTime={member.bannedAt}>{new Date(member.bannedAt).toLocaleString("ko-KR", { timeZone: "Asia/Seoul" })} KST</time></div><button type="button" className="btn btn-sm btn-outline-secondary" disabled={pending} onClick={() => { setTarget(member); setFeedback(null); }}>차단 해제</button></li>)}</ul>}
    {target && <ConfirmDialog title="차단을 해제할까요?" confirmLabel="차단 해제" pending={pending} onClose={() => setTarget(null)} onConfirm={() => void submit()}><p><strong>{target.name}</strong> 님이 이 방에 다시 가입할 수 있습니다. 자동으로 가입되지는 않습니다.</p><RoomActionError feedback={feedback}/></ConfirmDialog>}
  </section>;
}
