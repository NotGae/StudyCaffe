import { useRef, useState } from "react";
import { useRevalidator } from "react-router-dom";
import type { MemberProfile } from "../services/roomParticipants";
import { canKickMember, kickFeedback, kickStudyRoomMember } from "../services/roomKick";
import type { RoomActionFeedback } from "../services/roomActions";
import { RoomActionError } from "./RoomMembershipPolicy";
import { banRoomMember, banFeedback } from "../services/roomBans";
import { ConfirmDialog } from "./ConfirmDialog";

export function RoomKickDialog({ roomId, myId, ownerId, target, onClose, onKicked, action = "kick" }: {
  action?: "kick" | "ban"; roomId: number; myId: string; ownerId: string; target: MemberProfile; onClose: () => void; onKicked: () => void;
}) {
  const locked = useRef(false);
  const [pending, setPending] = useState(false);
  const [error, setError] = useState<RoomActionFeedback | null>(null);
  const { revalidate } = useRevalidator();
  async function submit() {
    if (locked.current || !canKickMember(myId, ownerId, target.memberId)) return;
    locked.current = true; setPending(true); setError(null);
    try { await (action === "ban" ? banRoomMember(roomId, target.memberId) : kickStudyRoomMember(roomId, target.memberId)); }
    catch (error) { setError(action === "ban" ? banFeedback(error, roomId, "ban") : kickFeedback(error, roomId)); locked.current = false; setPending(false); return; }
    if (action === "ban") window.dispatchEvent(new CustomEvent("room-ban-changed", { detail: roomId }));
    onKicked(); onClose(); void revalidate();
  }
  return <ConfirmDialog title={action === "ban" ? "참여자 차단 (밴)" : "참여자 강퇴"} danger confirmLabel={action === "ban" ? "차단" : "강퇴"} pending={pending} onClose={onClose} onConfirm={() => void submit()}>
    <p><strong>{target.name}</strong></p><p>{action === "ban" ? "이 참여자를 차단하시겠습니까? 이 방에 재가입할 수 없습니다." : "정말 이 참여자를 강퇴하시겠습니까? 다시 가입할 수 있습니다."}</p><RoomActionError feedback={error}/>
  </ConfirmDialog>;
}
