import { useId, useRef, useState } from "react";
import { ConfirmDialog } from "./ConfirmDialog";
import { RoomActionError } from "./RoomMembershipPolicy";
import { privateRoomPasswordError, rooms } from "../services/studyRooms";
import type { StudyRoom } from "../services/studyRooms";
import { roomSettingsFeedback } from "../services/roomActions";
import type { RoomActionFeedback } from "../services/roomActions";

type Setting = "PUBLIC" | "PRIVATE" | "password";
export function RoomAccessSettings({ room, pending, onPending, onChanged }: {
  room: StudyRoom; pending: boolean; onPending: (pending: boolean) => void;
  onChanged: (room: StudyRoom | undefined, message: string) => Promise<void>;
}) {
  const [setting, setSetting] = useState<Setting | null>(null);
  return <div className="mt-4 border-top pt-4">
    <h3 className="h6">공개 범위와 비밀번호</h3>
    <p className="small text-body-secondary">변경해도 기존 회원의 가입 상태와 진행 중인 공부는 유지됩니다. 비공개방도 방 목록에 표시됩니다.</p>
    {room.visibility ? <div className="d-flex gap-2 flex-wrap">
      <button type="button" className="btn btn-outline-secondary" disabled={pending} onClick={() => setSetting(room.visibility === "PRIVATE" ? "PUBLIC" : "PRIVATE")}>{room.visibility === "PRIVATE" ? "공개방으로 변경" : "비공개방으로 변경"}</button>
      {room.visibility === "PRIVATE" && <button type="button" className="btn btn-outline-secondary" disabled={pending} onClick={() => setSetting("password")}>비밀번호 변경</button>}
    </div> : <p role="status">현재 공개 범위를 확인할 수 없습니다. 방 정보를 새로고침해 주세요.</p>}
    {setting && <AccessDialog key={setting} setting={setting} room={room} pending={pending} onPending={onPending} onClose={() => setSetting(null)} onChanged={onChanged}/>}
  </div>;
}

function AccessDialog({ setting, room, pending, onPending, onClose, onChanged }: {
  setting: Setting; room: StudyRoom; pending: boolean; onPending: (pending: boolean) => void;
  onClose: () => void; onChanged: (room: StudyRoom | undefined, message: string) => Promise<void>;
}) {
  const inputId = useId();
  const locked = useRef(false);
  const [password, setPassword] = useState("");
  const [validation, setValidation] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<RoomActionFeedback | null>(null);
  const needsPassword = setting !== "PUBLIC";
  async function submit() {
    if (pending || locked.current) return;
    if ((setting === "password" && room.visibility !== "PRIVATE") || setting === room.visibility) {
      setFeedback({ message: "공개 범위가 변경되었습니다. 창을 닫고 현재 설정을 확인해 주세요." }); return;
    }
    const invalid = needsPassword ? privateRoomPasswordError(password) : null;
    setValidation(invalid);
    if (invalid) return;
    locked.current = true; onPending(true); setFeedback(null);
    const submitted = password; setPassword("");
    try {
      const updated = setting === "password"
        ? await rooms.changePassword(room.id, submitted)
        : await rooms.changeVisibility(room.id, setting === "PUBLIC" ? { visibility: "PUBLIC" } : { visibility: "PRIVATE", password: submitted });
      await onChanged(updated || undefined, setting === "password" ? "방 비밀번호를 변경했습니다." : "방 공개 범위를 변경했습니다.");
      onClose();
    } catch (error) { setFeedback(roomSettingsFeedback(error, room.id)); }
    finally { locked.current = false; onPending(false); }
  }
  return <ConfirmDialog title={setting === "password" ? "방 비밀번호 변경" : setting === "PRIVATE" ? "비공개방으로 변경할까요?" : "공개방으로 변경할까요?"} pending={pending} confirmLabel="변경하기" onClose={() => { if (!locked.current) onClose(); }} onConfirm={() => void submit()}>
    <p>{setting === "PUBLIC" ? "비밀번호가 제거되고 새 회원이 비밀번호 없이 가입할 수 있습니다." : setting === "PRIVATE" ? "새 회원은 설정한 비밀번호로 가입해야 합니다." : "현재 비밀번호 없이 새 비밀번호를 설정합니다. 이후 새 회원은 변경된 비밀번호로 가입해야 합니다."}</p>
    <p className="small">기존 회원의 가입 상태, 공부 세션과 채팅 이용은 유지됩니다.</p>
    <RoomActionError feedback={feedback}/>
    {needsPassword && <form onSubmit={event => { event.preventDefault(); void submit(); }}>
      <label className="form-label" htmlFor={inputId}>새 비밀번호</label>
      <input id={inputId} className="form-control" type="password" autoComplete="off" autoCapitalize="none" spellCheck={false} disabled={pending} value={password} aria-invalid={!!validation} aria-describedby={`${inputId}-help${validation ? ` ${inputId}-error` : ""}`} onChange={event => { setPassword(event.target.value); setValidation(null); }}/>
      <p id={`${inputId}-help`} className="form-text">최소 8 유니코드 문자, UTF-8 기준 최대 72바이트입니다. 앞뒤 공백도 비밀번호에 포함됩니다.</p>
      {validation && <p id={`${inputId}-error`} className="text-danger" role="alert">{validation}</p>}
    </form>}
  </ConfirmDialog>;
}
